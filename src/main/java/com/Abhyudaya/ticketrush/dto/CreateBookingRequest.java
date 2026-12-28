package com.Abhyudaya.ticketrush.dto;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateBookingRequest(
        @NotNull(message = "Event id is required")
        Long eventId,

        @NotEmpty(message = "Choose at least one seat")
        @Size(max = 6, message = "You can book at most 6 seats at once")
        List<@NotNull Long> seatIds
) {
}