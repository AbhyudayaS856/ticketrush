package com.Abhyudaya.ticketrush.controller;
import com.Abhyudaya.ticketrush.dto.TicketResponse;
import com.Abhyudaya.ticketrush.service.TicketService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/my")
    public List<TicketResponse> myTickets(@AuthenticationPrincipal Jwt jwt) {
        return ticketService.getMyTickets(Long.valueOf(jwt.getSubject()));
    }

    // Returns a PNG image instead of JSON
    @GetMapping("/{code}/qr")
    public ResponseEntity<byte[]> qrCode(@AuthenticationPrincipal Jwt jwt, @PathVariable String code) {
        byte[] png = ticketService.qrCodePng(Long.valueOf(jwt.getSubject()), code);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }
}