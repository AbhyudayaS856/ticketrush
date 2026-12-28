package com.Abhyudaya.ticketrush.repository;
import com.Abhyudaya.ticketrush.entity.Seat;
import com.Abhyudaya.ticketrush.entity.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    // All seats of one event, in the order they were created (A1, A2, ...)
    List<Seat> findByEventIdOrderByIdAsc(Long eventId);

    // How many seats of an event have a given status, e.g. AVAILABLE
    long countByEventIdAndStatus(Long eventId, SeatStatus status);
}