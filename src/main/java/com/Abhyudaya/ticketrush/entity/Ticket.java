package com.Abhyudaya.ticketrush.entity;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(nullable = false)
    private String seatLabel;

    // The secret code inside the QR. Unique and unguessable.
    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    @Column(nullable = false)
    private Instant issuedAt;

    // When it was scanned at the gate (empty until then)
    private Instant checkedInAt;

    protected Ticket() {
    }

    public Ticket(Booking booking, Event event, String seatLabel, String code) {
        this.booking = booking;
        this.event = event;
        this.seatLabel = seatLabel;
        this.code = code;
        this.status = TicketStatus.VALID;
        this.issuedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public Event getEvent() { return event; }
    public String getSeatLabel() { return seatLabel; }
    public String getCode() { return code; }
    public TicketStatus getStatus() { return status; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getCheckedInAt() { return checkedInAt; }

    public void markUsed(Instant when) {
        this.status = TicketStatus.USED;
        this.checkedInAt = when;
    }

    public void cancel() {
        this.status = TicketStatus.CANCELLED;
    }
}