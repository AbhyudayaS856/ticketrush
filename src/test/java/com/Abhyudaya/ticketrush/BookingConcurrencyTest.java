package com.Abhyudaya.ticketrush;
import com.Abhyudaya.ticketrush.dto.CreateBookingRequest;
import com.Abhyudaya.ticketrush.entity.Event;
import com.Abhyudaya.ticketrush.entity.Role;
import com.Abhyudaya.ticketrush.entity.Seat;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class BookingConcurrencyTest {

    private static final int ATTEMPTS = 100;

    @Autowired private BookingService bookingService;
    @Autowired private EventRepository eventRepository;
    @Autowired private SeatRepository seatRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private BookingRepository bookingRepository;

    @Test
    void onlyOneOfManySimultaneousBookingsForTheSameSeatSucceeds() throws Exception {
        // 1. One event with exactly one seat
        Event event = eventRepository.save(new Event(
                "Concurrency test", null, "Test hall",
                LocalDateTime.now().plusDays(1), 1, 1));
        Seat seat = seatRepository.save(new Seat(event, "A1"));

        // 2. 100 different students
        String run = UUID.randomUUID().toString().substring(0, 8);
        List<User> users = new ArrayList<>();
        for (int i = 0; i < ATTEMPTS; i++) {
            users.add(new User("Tester " + i, "tester" + i + "-" + run + "@test.com",
                    "not-a-real-hash", Role.STUDENT));
        }
        userRepository.saveAll(users);

        // 3. All 100 try to book the same seat at the same instant
        ExecutorService pool = Executors.newFixedThreadPool(ATTEMPTS);
        CountDownLatch ready = new CountDownLatch(ATTEMPTS);
        CountDownLatch startSignal = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (User user : users) {
            pool.submit(() -> {
                ready.countDown();
                startSignal.await();          // wait for the starting gun
                try {
                    bookingService.book(user.getId(),
                            new CreateBookingRequest(event.getId(), List.of(seat.getId())));
                    succeeded.incrementAndGet();
                } catch (Exception e) {
                    rejected.incrementAndGet();
                }
                return null;
            });
        }

        ready.await();            // everyone is lined up
        startSignal.countDown();  // GO!
        pool.shutdown();
        pool.awaitTermination(60, TimeUnit.SECONDS);

        long bookingsInDatabase = bookingRepository.countByEventId(event.getId());

        System.out.println("=== Concurrency test results ===");
        System.out.println("Succeeded:            " + succeeded.get());
        System.out.println("Rejected:             " + rejected.get());
        System.out.println("Bookings in database: " + bookingsInDatabase);

        // 4. The rule: one seat can only ever be sold once
        assertEquals(1, succeeded.get(), "Exactly one booking should succeed");
        assertEquals(1, bookingsInDatabase, "Exactly one booking should be saved");
    }
}