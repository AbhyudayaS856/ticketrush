package com.Abhyudaya.ticketrush.service;
import com.Abhyudaya.ticketrush.dto.CreateEventRequest;
import com.Abhyudaya.ticketrush.dto.EventResponse;
import com.Abhyudaya.ticketrush.dto.SeatResponse;
import com.Abhyudaya.ticketrush.entity.Event;
import com.Abhyudaya.ticketrush.entity.Seat;
import com.Abhyudaya.ticketrush.entity.SeatStatus;
import com.Abhyudaya.ticketrush.repository.EventRepository;
import com.Abhyudaya.ticketrush.repository.SeatRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
@Service
public class EventService {

    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;

    // Spring automatically passes in the repositories (dependency injection)
    public EventService(EventRepository eventRepository, SeatRepository seatRepository) {
        this.eventRepository = eventRepository;
        this.seatRepository = seatRepository;
    }

    @CacheEvict(value = "events", allEntries = true)
    @Transactional
    public EventResponse createEvent(CreateEventRequest request) {
        Event event = new Event(
                request.name(),
                request.description(),
                request.venue(),
                request.startTime(),
                request.seatRows(),
                request.seatsPerRow()
        );
        event = eventRepository.save(event);

        // Generate seats: rows A, B, C... and numbers 1, 2, 3...
        List<Seat> seats = new ArrayList<>();
        for (int row = 0; row < request.seatRows(); row++) {
            char rowLetter = (char) ('A' + row);
            for (int number = 1; number <= request.seatsPerRow(); number++) {
                seats.add(new Seat(event, rowLetter + String.valueOf(number)));
            }
        }
        seatRepository.saveAll(seats);

        return toResponse(event);
    }

    @Cacheable(value = "event", key = "#id")
    @Transactional(readOnly = true)
    public EventResponse getEvent(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Event " + id + " not found"));
        return toResponse(event);
    }

    @Cacheable("events")
    @Transactional(readOnly = true)
    public List<EventResponse> listEvents() {
        return eventRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    // Converts the database entity into the API response shape
    @Cacheable(value = "seatMap", key = "#eventId")
    @Transactional(readOnly = true)
    public List<SeatResponse> getSeats(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Event " + eventId + " not found");
        }
        return seatRepository.findByEventIdOrderByIdAsc(eventId).stream()
                .map(seat -> new SeatResponse(seat.getId(), seat.getLabel(), seat.getStatus()))
                .toList();
    }
    private EventResponse toResponse(Event event) {
        long available = seatRepository.countByEventIdAndStatus(event.getId(), SeatStatus.AVAILABLE);
        return new EventResponse(
                event.getId(),
                event.getName(),
                event.getDescription(),
                event.getVenue(),
                event.getStartTime(),
                event.getSeatRows() * event.getSeatsPerRow(),
                available
        );
    }
}