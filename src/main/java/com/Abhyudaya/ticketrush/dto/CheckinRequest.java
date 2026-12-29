package com.Abhyudaya.ticketrush.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CheckinRequest(
        // Which event this gate is for
        @NotNull(message = "Event id is required")
        Long eventId,

        // The code read from the QR
        @NotBlank(message = "Ticket code is required")
        String code
) {
}