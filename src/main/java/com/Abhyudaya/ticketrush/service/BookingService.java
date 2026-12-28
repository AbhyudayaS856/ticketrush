package com.Abhyudaya.ticketrush.service;
import com.Abhyudaya.ticketrush.dto.BookingResponse;
import com.Abhyudaya.ticketrush.dto.CreateBookingRequest;
import com.Abhyudaya.ticketrush.entity.Booking;
import com.Abhyudaya.ticketrush.entity.Event;
import com.Abhyudaya.ticketrush.entity.Seat;
import com.Abhyudaya.ticketrush.entity.User;
import com.Abhyudaya.ticketrush.repository.BookingRepository;
import com.Abhyudaya.ticketrush.repository.EventRepository;
import com.Abhyudaya.ticketrush.repository.SeatRepository;
import com.Abhyudaya.ticketrush.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    public BookingService(BookingRepository bookingRepository,
                          SeatRepository seatRepository,
                          EventRepository eventRepository,
                          UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.seatRepository = seatRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public BookingResponse book(Long userId, CreateBookingRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Event event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Event " + request.eventId() + " not found"));

        // Remove duplicates, e.g. [5, 5, 6] -> [5, 6]
        Set<Long> seatIds = new LinkedHashSet<>(request.seatIds());

        List<Seat> seats = seatRepository.findAllByIdForUpdate(seatIds);
        if (seats.size() != seatIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "One or more seats were not found");
        }

        for (Seat seat : seats) {
            if (!seat.getEvent().getId().equals(event.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Seat " + seat.getLabel() + " does not belong to this event");
            }
            // Safe: the seat rows are locked, so no other booking can
            // change them between this check and our save.
            if (!seat.isAvailable()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Seat " + seat.getLabel() + " is already booked");
            }
        }

        Booking booking = bookingRepository.save(new Booking(user, event));
        for (Seat seat : seats) {
            seat.markBooked(booking);
        }
        seatRepository.saveAll(seats);

        List<String> labels = seats.stream().map(Seat::getLabel).toList();
        return new BookingResponse(booking.getId(), event.getId(), event.getName(), labels, booking.getCreatedAt());
    }
}