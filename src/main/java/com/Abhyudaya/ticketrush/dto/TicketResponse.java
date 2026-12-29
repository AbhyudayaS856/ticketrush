package com.Abhyudaya.ticketrush.dto;
import com.Abhyudaya.ticketrush.entity.TicketStatus;

import java.time.Instant;
import java.time.LocalDateTime;

public record TicketResponse(
        Long ticketId,
        String code,
        Long eventId,
        String eventName,
        String venue,
        LocalDateTime eventStartTime,
        String seat,
        TicketStatus status,
        Instant checkedInAt
) {
}