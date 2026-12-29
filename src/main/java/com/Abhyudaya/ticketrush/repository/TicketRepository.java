package com.Abhyudaya.ticketrush.repository;
import com.Abhyudaya.ticketrush.entity.Ticket;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByBookingId(Long bookingId);

    // A user's tickets, newest first
    List<Ticket> findByBookingUserIdOrderByIssuedAtDesc(Long userId);

    Optional<Ticket> findByCode(String code);

    // For gate scanning: load the ticket AND lock it (Part C)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.code = :code")
    Optional<Ticket> findByCodeForUpdate(@Param("code") String code);
}