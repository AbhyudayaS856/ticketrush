package com.Abhyudaya.ticketrush.controller;
import com.Abhyudaya.ticketrush.dto.BookingResponse;
import com.Abhyudaya.ticketrush.dto.CreateBookingRequest;
import com.Abhyudaya.ticketrush.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@AuthenticationPrincipal Jwt jwt,
                                @Valid @RequestBody CreateBookingRequest request) {
        return bookingService.book(userId(jwt), request);
    }

    // The logged-in user's bookings
    @GetMapping("/my")
    public List<BookingResponse> myBookings(@AuthenticationPrincipal Jwt jwt) {
        return bookingService.getMyBookings(userId(jwt));
    }

    // Cancel a booking (frees its seats)
    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return bookingService.cancel(userId(jwt), id);
    }

    // Pay for a held booking. The client sends a unique Idempotency-Key per payment attempt.
    @PostMapping("/{id}/pay")
    public BookingResponse pay(@AuthenticationPrincipal Jwt jwt,
                               @PathVariable Long id,
                               @RequestHeader("Idempotency-Key") String idempotencyKey) {
        if (idempotencyKey.isBlank() || idempotencyKey.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must be 1 to 100 characters");
        }
        return bookingService.pay(userId(jwt), id, idempotencyKey);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}