package com.Abhyudaya.ticketrush.service;
import com.Abhyudaya.ticketrush.dto.TicketResponse;
import com.Abhyudaya.ticketrush.entity.Booking;
import com.Abhyudaya.ticketrush.entity.Ticket;
import com.Abhyudaya.ticketrush.repository.TicketRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

@Service
public class TicketService {

    // Cryptographically secure: its output can't be predicted
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    // One ticket per seat, each with its own secret code
    @Transactional
    public void issueTickets(Booking booking) {
        List<Ticket> tickets = booking.getSeatLabelList().stream()
                .map(seat -> new Ticket(booking, booking.getEvent(), seat, newCode()))
                .toList();
        ticketRepository.saveAll(tickets);
    }

    @Transactional
    public void cancelTicketsFor(Booking booking) {
        ticketRepository.findByBookingId(booking.getId()).forEach(Ticket::cancel);
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getMyTickets(Long userId) {
        return ticketRepository.findByBookingUserIdOrderByIssuedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    // The QR image for one of YOUR tickets
    @Transactional(readOnly = true)
    public byte[] qrCodePng(Long userId, String code) {
        Ticket ticket = ticketRepository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
        if (!ticket.getBooking().getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found");
        }
        return renderQr(ticket.getCode());
    }

    // 16 random bytes = 128 bits, written as ~22 URL-safe characters
    private String newCode() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private byte[] renderQr(String text) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Could not create QR code", e);
        }
    }

    private TicketResponse toResponse(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getCode(),
                ticket.getEvent().getId(),
                ticket.getEvent().getName(),
                ticket.getEvent().getVenue(),
                ticket.getEvent().getStartTime(),
                ticket.getSeatLabel(),
                ticket.getStatus(),
                ticket.getCheckedInAt()
        );
    }
}