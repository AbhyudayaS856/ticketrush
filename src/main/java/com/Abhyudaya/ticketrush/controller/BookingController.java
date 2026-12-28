package com.Abhyudaya.ticketrush.controller;
import com.Abhyudaya.ticketrush.dto.BookingResponse;
import com.Abhyudaya.ticketrush.dto.CreateBookingRequest;
import com.Abhyudaya.ticketrush.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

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
        Long userId = Long.valueOf(jwt.getSubject());
        return bookingService.book(userId, request);
    }
}