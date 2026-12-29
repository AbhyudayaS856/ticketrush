package com.Abhyudaya.ticketrush;
import com.Abhyudaya.ticketrush.dto.BookingResponse;
import com.Abhyudaya.ticketrush.dto.CreateBookingRequest;
import com.Abhyudaya.ticketrush.entity.BookingStatus;
import com.Abhyudaya.ticketrush.entity.Event;
import com.Abhyudaya.ticketrush.entity.Role;
import com.Abhyudaya.ticketrush.entity.Seat;
import com.Abhyudaya.ticketrush.entity.SeatStatus;
import com.Abhyudaya.ticketrush.entity.User;
import com.Abhyudaya.ticketrush.repository.BookingRepository;
import com.Abhyudaya.ticketrush.repository.EventRepository;
import com.Abhyudaya.ticketrush.repository.SeatRepository;
import com.Abhyudaya.ticketrush.repository.UserRepository;
import com.Abhyudaya.ticketrush.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Hold time of 0 minutes: every hold expires immediately
@SpringBootTest(properties = "app.booking.hold-minutes=0")
class HoldExpiryTest {

    @Autowired private BookingService bookingService;
    @Autowired private EventRepository eventRepository;
    @Autowired private SeatRepository seatRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private BookingRepository bookingRepository;

    @Test
    void expiredHoldReleasesTheSeat() throws Exception {
        Event event = eventRepository.save(new Event(
                "Expiry test", null, "Test hall", LocalDateTime.now().plusDays(1), 1, 1));
        Seat seat = seatRepository.save(new Seat(event, "A1"));
        User user = userRepository.save(new User("Expiry tester",
                "expiry-" + UUID.randomUUID() + "@test.com", "not-a-real-hash", Role.STUDENT));

        BookingResponse booking = bookingService.book(user.getId(),
                new CreateBookingRequest(event.getId(), List.of(seat.getId())));
        assertEquals(BookingStatus.PENDING_PAYMENT, booking.status());

        Thread.sleep(50); // let the (zero-length) hold pass
        bookingService.releaseExpiredHolds();

        assertEquals(SeatStatus.AVAILABLE,
                seatRepository.findById(seat.getId()).orElseThrow().getStatus());
        assertEquals(BookingStatus.EXPIRED,
                bookingRepository.findById(booking.bookingId()).orElseThrow().getStatus());
    }
}