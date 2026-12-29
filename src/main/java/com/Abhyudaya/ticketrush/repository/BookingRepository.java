package com.Abhyudaya.ticketrush.repository;
import com.Abhyudaya.ticketrush.entity.Booking;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.Abhyudaya.ticketrush.entity.BookingStatus;
import java.time.Instant;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    long countByEventId(Long eventId);

    // A user's bookings, newest first
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);


    // Loads a booking and locks its row, so two cancels can't run at once
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);


    // Bookings still waiting for payment whose hold time has passed
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, Instant time);
}