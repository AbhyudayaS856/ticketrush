package com.Abhyudaya.ticketrush.repository;
import com.Abhyudaya.ticketrush.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {
}