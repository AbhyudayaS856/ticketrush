package com.Abhyudaya.ticketrush.controller;
import com.Abhyudaya.ticketrush.dto.CreateEventRequest;
import com.Abhyudaya.ticketrush.dto.EventResponse;
import com.Abhyudaya.ticketrush.dto.SeatResponse;
import com.Abhyudaya.ticketrush.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    // Create an event and generate its seats
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(@Valid @RequestBody CreateEventRequest request) {
        return eventService.createEvent(request);
    }

    // List all events
    @GetMapping
    public List<EventResponse> listEvents() {
        return eventService.listEvents();
    }

    // Get one event by its id
    @GetMapping("/{id}")
    public EventResponse getEvent(@PathVariable Long id) {
        return eventService.getEvent(id);
    }

    // Seat map: all seats of an event with their status
    @GetMapping("/{id}/seats")
    public List<SeatResponse> getSeats(@PathVariable Long id) {
        return eventService.getSeats(id);
    }
}