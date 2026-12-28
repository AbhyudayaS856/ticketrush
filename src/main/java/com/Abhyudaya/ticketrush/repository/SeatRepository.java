package com.Abhyudaya.ticketrush.repository;
import com.Abhyudaya.ticketrush.entity.Seat;
import com.Abhyudaya.ticketrush.entity.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    // All seats of one event, in the order they were created (A1, A2, ...)
    List<Seat> findByEventIdOrderByIdAsc(Long eventId);

    // How many seats of an event have a given status, e.g. AVAILABLE
    long countByEventIdAndStatus(Long eventId, SeatStatus status);

    // Loads the seats AND locks their rows until the transaction ends.
    // Other transactions trying to lock the same seats must wait.
    // Sorted by id so every request locks seats in the same order (prevents deadlocks).
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.id in :ids order by s.id")
    List<Seat> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);
}