package com.Abhyudaya.ticketrush.dto;
import java.time.Instant;
import java.util.List;

public record BookingResponse(
        Long bookingId,
        Long eventId,
        String eventName,
        List<String> seats,
        Instant createdAt
) {
}