package com.Abhyudaya.ticketrush;
import com.Abhyudaya.ticketrush.dto.CheckinRequest;
import com.Abhyudaya.ticketrush.entity.Booking;
import com.Abhyudaya.ticketrush.entity.Event;
import com.Abhyudaya.ticketrush.entity.Role;
import com.Abhyudaya.ticketrush.entity.Ticket;
import com.Abhyudaya.ticketrush.entity.TicketStatus;
import com.Abhyudaya.ticketrush.entity.User;
import com.Abhyudaya.ticketrush.repository.BookingRepository;
import com.Abhyudaya.ticketrush.repository.EventRepository;
import com.Abhyudaya.ticketrush.repository.TicketRepository;
import com.Abhyudaya.ticketrush.repository.UserRepository;
import com.Abhyudaya.ticketrush.service.CheckinService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class GateCheckinConcurrencyTest {

    private static final int GATES = 50;

    @Autowired private CheckinService checkinService;
    @Autowired private EventRepository eventRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private TicketRepository ticketRepository;

    @Test
    void aTicketCanOnlyBeUsedOnceEvenWhenScannedAtManyGatesAtOnce() throws Exception {
        // 1. One event, one user, one booking, one valid ticket
        Event event = eventRepository.save(new Event(
                "Gate test", null, "Test hall", LocalDateTime.now().plusDays(1), 1, 1));
        User user = userRepository.save(new User("Gate tester",
                "gate-" + UUID.randomUUID() + "@test.com", "not-a-real-hash", Role.STUDENT));
        Booking booking = bookingRepository.save(
                new Booking(user, event, Instant.now().plusSeconds(300)));
        String code = "test-" + UUID.randomUUID();
        Ticket ticket = ticketRepository.save(new Ticket(booking, event, "A1", code));

        // 2. 50 gates scan the same QR at the same instant
        ExecutorService pool = Executors.newFixedThreadPool(GATES);
        CountDownLatch ready = new CountDownLatch(GATES);
        CountDownLatch startSignal = new CountDownLatch(1);
        AtomicInteger admitted = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();

        for (int i = 0; i < GATES; i++) {
            pool.submit(() -> {
                ready.countDown();
                startSignal.await();
                try {
                    checkinService.checkIn(new CheckinRequest(event.getId(), code));
                    admitted.incrementAndGet();
                } catch (Exception e) {
                    refused.incrementAndGet();
                }
                return null;
            });
        }

        ready.await();
        startSignal.countDown();
        pool.shutdown();
        pool.awaitTermination(60, TimeUnit.SECONDS);

        System.out.println("=== Gate check-in test results ===");
        System.out.println("Admitted: " + admitted.get());
        System.out.println("Refused:  " + refused.get());

        // 3. Exactly one gate lets them in, and the ticket ends up USED
        assertEquals(1, admitted.get(), "Exactly one gate should admit the ticket");
        assertEquals(TicketStatus.USED,
                ticketRepository.findById(ticket.getId()).orElseThrow().getStatus());
    }
}