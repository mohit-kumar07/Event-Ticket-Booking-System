package com.eventbooking.service;

import com.eventbooking.dto.AddSeatsRequest;
import com.eventbooking.dto.EventRequest;
import com.eventbooking.dto.EventResponse;
import com.eventbooking.dto.EventSearchCriteria;
import com.eventbooking.entity.Event;
import com.eventbooking.exception.ConflictException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.repository.EventSpecifications;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Application service managing event catalog operations.
 */
@Service
public class EventService {

    public static final int MAX_SEATS_PER_ADD = 5;

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final Clock clock;

    public EventService(EventRepository eventRepository, BookingRepository bookingRepository, Clock clock) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.clock = clock;
    }

    @Transactional
    public EventResponse createEvent(EventRequest request) {
        String normalizedCode = request.code().trim();
        if (eventRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("An event with code '" + normalizedCode + "' already exists");
        }

        Event event = new Event(
                normalizedCode,
                request.name().trim(),
                request.venue().trim(),
                request.category(),
                request.dateTime(),
                request.price(),
                request.seatsAvailable()
        );
        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listUpcomingEvents() {
        LocalDateTime now = LocalDateTime.now(clock);
        return eventRepository.findByDateTimeAfterOrderByDateTimeAsc(now).stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> searchEvents(EventSearchCriteria criteria) {
        return eventRepository.findAll(
                        EventSpecifications.withCriteria(criteria),
                        Sort.by(Sort.Direction.ASC, "dateTime"))
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional
    public EventResponse updateEvent(Long id, EventRequest request) {
        Event event = findEventOrThrow(id);
        String normalizedCode = request.code().trim();
        if (eventRepository.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new ConflictException("An event with code '" + normalizedCode + "' already exists");
        }

        applyRequest(event, normalizedCode, request);
        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = findEventOrThrow(id);
        if (bookingRepository.existsByEventId(id)) {
            throw new ConflictException("Cannot delete an event that has existing bookings");
        }
        eventRepository.delete(event);
    }

    @Transactional
    public EventResponse addSeats(Long id, AddSeatsRequest request) {
        if (request == null || request.seats() == null || request.seats() < 1) {
            throw new IllegalArgumentException("Seats must be a whole number >= 1");
        }
        if (request.seats() > MAX_SEATS_PER_ADD) {
            throw new IllegalArgumentException("Seats to add cannot exceed " + MAX_SEATS_PER_ADD);
        }
        Event event = findEventOrThrow(id);
        event.setSeatsAvailable(event.getSeatsAvailable() + request.seats());
        return EventResponse.from(eventRepository.save(event));
    }

    private void applyRequest(Event event, String normalizedCode, EventRequest request) {
        event.setCode(normalizedCode);
        event.setName(request.name().trim());
        event.setVenue(request.venue().trim());
        event.setCategory(request.category());
        event.setDateTime(request.dateTime());
        event.setPrice(request.price());
        event.setSeatsAvailable(request.seatsAvailable());
    }

    private Event findEventOrThrow(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
    }
}
