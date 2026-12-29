package com.Abhyudaya.ticketrush.controller;
import com.Abhyudaya.ticketrush.dto.BookingResponse;
import com.Abhyudaya.ticketrush.dto.CreateBookingRequest;
import com.Abhyudaya.ticketrush.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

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

    // Confirm a held booking (in Phase 6 this becomes the payment step)
    @PostMapping("/{id}/confirm")
    public BookingResponse confirm(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return bookingService.confirm(userId(jwt), id);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}