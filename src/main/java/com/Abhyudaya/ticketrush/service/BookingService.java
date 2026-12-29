package com.Abhyudaya.ticketrush.service;
import com.Abhyudaya.ticketrush.dto.BookingResponse;
import com.Abhyudaya.ticketrush.dto.CreateBookingRequest;
import com.Abhyudaya.ticketrush.entity.Booking;
import com.Abhyudaya.ticketrush.entity.BookingStatus;
import com.Abhyudaya.ticketrush.entity.Event;
import com.Abhyudaya.ticketrush.entity.Seat;
import com.Abhyudaya.ticketrush.entity.User;
import com.Abhyudaya.ticketrush.repository.BookingRepository;
import com.Abhyudaya.ticketrush.repository.EventRepository;
import com.Abhyudaya.ticketrush.repository.SeatRepository;
import com.Abhyudaya.ticketrush.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final Duration holdDuration;
    private final TicketService ticketService;

    public BookingService(BookingRepository bookingRepository,
                          SeatRepository seatRepository,
                          EventRepository eventRepository,
                          UserRepository userRepository,
                          TicketService ticketService,
                          @Value("${app.booking.hold-minutes}") long holdMinutes) {
        this.bookingRepository = bookingRepository;
        this.seatRepository = seatRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.ticketService = ticketService;
        this.holdDuration = Duration.ofMinutes(holdMinutes);
    }

    // Step 1: HOLD the seats for a few minutes
    @Transactional
    public BookingResponse book(Long userId, CreateBookingRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Event event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Event " + request.eventId() + " not found"));

        Set<Long> seatIds = new LinkedHashSet<>(request.seatIds());

        // Loads the seats and LOCKS their rows until this transaction ends
        List<Seat> seats = seatRepository.findAllByIdForUpdate(seatIds);
        if (seats.size() != seatIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "One or more seats were not found");
        }

        for (Seat seat : seats) {
            if (!seat.getEvent().getId().equals(event.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Seat " + seat.getLabel() + " does not belong to this event");
            }
            // Safe: rows are locked. HELD and BOOKED seats both count as taken.
            if (!seat.isAvailable()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Seat " + seat.getLabel() + " is not available");
            }
        }

        Booking booking = bookingRepository.save(
                new Booking(user, event, Instant.now().plus(holdDuration)));
        for (Seat seat : seats) {
            seat.markHeld(booking);
        }
        seatRepository.saveAll(seats);
        booking.setSeatLabels(seats.stream().map(Seat::getLabel).toList());

        return toResponse(booking);
    }

    // Step 2: PAY within the hold time. Safe to retry with the same Idempotency-Key.
    @Transactional
    public BookingResponse pay(Long userId, Long bookingId, String idempotencyKey) {
        Booking booking = lockOwnBooking(userId, bookingId);

        // Retry of a payment that already went through: return the same result
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            if (idempotencyKey.equals(booking.getPaymentReference())) {
                return toResponse(booking);
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking is already paid");
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking cannot be paid because it is " + booking.getStatus());
        }
        if (booking.isHoldExpired(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Your hold has expired. Please book the seats again.");
        }

        // A real app would call the payment gateway here (e.g. Razorpay),
        // passing the same idempotency key so the gateway never charges twice.

        for (Seat seat : lockSeatsOf(booking)) {
            if (belongsTo(seat, booking)) {
                seat.markBooked();
            }
        }
        booking.confirm(idempotencyKey);
        ticketService.issueTickets(booking);
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId) {
        Booking booking = lockOwnBooking(userId, bookingId);

        if (booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.EXPIRED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking is already " + booking.getStatus());
        }
        if (booking.getEvent().getStartTime().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot cancel after the event has started");
        }

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            ticketService.cancelTicketsFor(booking);
        }
        releaseSeats(booking);
        booking.cancel();
        return toResponse(booking);
    }

    // Called by the background job: frees seats whose hold has run out
    @Transactional
    public int releaseExpiredHolds() {
        Instant now = Instant.now();
        List<Booking> expired = bookingRepository
                .findByStatusAndExpiresAtBefore(BookingStatus.PENDING_PAYMENT, now);

        int released = 0;
        for (Booking candidate : expired) {
            // Lock and re-check: the user might have confirmed in the meantime
            Booking booking = bookingRepository.findByIdForUpdate(candidate.getId()).orElse(null);
            if (booking != null && booking.isHoldExpired(now)) {
                releaseSeats(booking);
                booking.expire();
                released++;
            }
        }
        return released;
    }

    // ----- helpers -----

    private Booking lockOwnBooking(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        // Someone else's booking: answer "not found", so we don't reveal that it exists
        if (!booking.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found");
        }
        return booking;
    }

    private List<Seat> lockSeatsOf(Booking booking) {
        List<Long> seatIds = booking.getSeats().stream().map(Seat::getId).toList();
        return seatRepository.findAllByIdForUpdate(seatIds);
    }

    private boolean belongsTo(Seat seat, Booking booking) {
        return seat.getBooking() != null && seat.getBooking().getId().equals(booking.getId());
    }

    private void releaseSeats(Booking booking) {
        for (Seat seat : lockSeatsOf(booking)) {
            if (belongsTo(seat, booking)) {
                seat.release();
            }
        }
    }

    private BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getEvent().getId(),
                booking.getEvent().getName(),
                booking.getSeatLabelList(),
                booking.getStatus(),
                booking.getExpiresAt(),
                booking.getCreatedAt()
        );
    }
}