package com.Abhyudaya.ticketrush.service;
import com.Abhyudaya.ticketrush.dto.CheckinRequest;
import com.Abhyudaya.ticketrush.dto.CheckinResponse;
import com.Abhyudaya.ticketrush.entity.Ticket;
import com.Abhyudaya.ticketrush.entity.TicketStatus;
import com.Abhyudaya.ticketrush.repository.TicketRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class CheckinService {

    private final TicketRepository ticketRepository;

    public CheckinService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Transactional
    public CheckinResponse checkIn(CheckinRequest request) {
        // Load AND lock the ticket, so two gates can't both admit it
        Ticket ticket = ticketRepository.findByCodeForUpdate(request.code())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid ticket"));

        if (!ticket.getEvent().getId().equals(request.eventId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This ticket is for a different event");
        }
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This ticket was cancelled");
        }
        if (ticket.getStatus() == TicketStatus.USED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This ticket was already used at " + ticket.getCheckedInAt());
        }

        ticket.markUsed(Instant.now());

        return new CheckinResponse(
                ticket.getId(),
                ticket.getEvent().getName(),
                ticket.getSeatLabel(),
                ticket.getBooking().getUser().getName(),
                ticket.getCheckedInAt()
        );
    }
}