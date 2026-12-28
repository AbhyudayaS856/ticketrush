package com.Abhyudaya.ticketrush.dto;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record CreateEventRequest(
        @NotBlank(message = "Event name is required")
        String name,

        @Size(max = 1000, message = "Description can be at most 1000 characters")
        String description,

        @NotBlank(message = "Venue is required")
        String venue,

        @NotNull(message = "Start time is required")
        @Future(message = "Start time must be in the future")
        LocalDateTime startTime,

        @Min(value = 1, message = "At least 1 row")
        @Max(value = 26, message = "At most 26 rows (A to Z)")
        int seatRows,

        @Min(value = 1, message = "At least 1 seat per row")
        @Max(value = 50, message = "At most 50 seats per row")
        int seatsPerRow
) {
}