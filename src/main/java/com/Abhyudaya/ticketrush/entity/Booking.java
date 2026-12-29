package com.Abhyudaya.ticketrush.entity;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Who made the booking
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    // For which event
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(nullable = false)
    private Instant createdAt;

    // The default fills in existing rows when this column is added
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20) default 'CONFIRMED'")
    private BookingStatus status;

    // Snapshot of the seats at booking time, e.g. "A1,A2"
    @Column(length = 500)
    private String seatLabels;

    // When the hold runs out (only used while PENDING_PAYMENT)
    private Instant expiresAt;

    // The Idempotency-Key used to pay. Unique, so one key can never pay twice.
    @Column(unique = true, length = 100)
    private String paymentReference;

    // The seats in this booking (each Seat points back to its booking)
    @OneToMany(mappedBy = "booking")
    private List<Seat> seats = new ArrayList<>();

    protected Booking() {
    }

    public Booking(User user, Event event, Instant expiresAt) {
        this.user = user;
        this.event = event;
        this.createdAt = Instant.now();
        this.status = BookingStatus.PENDING_PAYMENT;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Event getEvent() { return event; }
    public Instant getCreatedAt() { return createdAt; }
    public List<Seat> getSeats() { return seats; }
    public BookingStatus getStatus() { return status; }

    public void setSeatLabels(List<String> labels) {
        this.seatLabels = String.join(",", labels);
    }

    public List<String> getSeatLabelList() {
        return (seatLabels == null) ? List.of() : List.of(seatLabels.split(","));
    }

    public void cancel() {
        this.status = BookingStatus.CANCELLED;
    }

    public Instant getExpiresAt() { return expiresAt; }

    public void confirm(String paymentReference) {
        this.status = BookingStatus.CONFIRMED;
        this.expiresAt = null;
        this.paymentReference = paymentReference;
    }

    public String getPaymentReference() { return paymentReference; }

    public void expire() {
        this.status = BookingStatus.EXPIRED;
    }

    public boolean isHoldExpired(Instant now) {
        return status == BookingStatus.PENDING_PAYMENT
                && expiresAt != null
                && expiresAt.isBefore(now);
    }
}