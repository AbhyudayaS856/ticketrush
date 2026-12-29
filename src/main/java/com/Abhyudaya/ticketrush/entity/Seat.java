package com.Abhyudaya.ticketrush.entity;
import jakarta.persistence.*;

@Entity
@Table(
        name = "seats",
        uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "seat_label"})
)
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Many seats belong to one event
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    // e.g. "A1", "B12"
    @Column(name = "seat_label", nullable = false)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatStatus status;

    // Which booking this seat belongs to (empty while the seat is available)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    protected Seat() {
    }

    public Seat(Event event, String label) {
        this.event = event;
        this.label = label;
        this.status = SeatStatus.AVAILABLE;
    }

    public Long getId() { return id; }
    public Event getEvent() { return event; }
    public String getLabel() { return label; }
    public SeatStatus getStatus() { return status; }
    public Booking getBooking() { return booking; }

    public boolean isAvailable() {
        return status == SeatStatus.AVAILABLE;
    }

    // Step 1: seat is reserved for a booking that hasn't been paid yet
    public void markHeld(Booking booking) {
        this.status = SeatStatus.HELD;
        this.booking = booking;
    }

    // Step 2: the booking was paid, so the seat is sold
    public void markBooked() {
        this.status = SeatStatus.BOOKED;
    }

    public void release() {
        this.status = SeatStatus.AVAILABLE;
        this.booking = null;
    }
}