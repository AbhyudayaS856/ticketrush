package com.Abhyudaya.ticketrush.dto;
import java.time.Instant;

public record CheckinResponse(
        Long ticketId,
        String eventName,
        String seat,
        String holderName,
        Instant checkedInAt
) {
}