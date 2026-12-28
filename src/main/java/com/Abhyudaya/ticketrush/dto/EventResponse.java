package com.Abhyudaya.ticketrush.dto;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String name,
        String description,
        String venue,
        LocalDateTime startTime,
        int totalSeats,
        long availableSeats
) {
}
