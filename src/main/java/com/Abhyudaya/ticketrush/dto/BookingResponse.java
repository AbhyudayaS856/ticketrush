package com.Abhyudaya.ticketrush.dto;
import com.Abhyudaya.ticketrush.entity.BookingStatus;

import java.time.Instant;
import java.util.List;

public record BookingResponse(
        Long bookingId,
        Long eventId,
        String eventName,
        List<String> seats,
        BookingStatus status,
        Instant expiresAt,   // "pay before this time" (empty once confirmed)
        Instant createdAt
) {
}