package com.Abhyudaya.ticketrush.repository;
import com.Abhyudaya.ticketrush.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    long countByEventId(Long eventId);
}