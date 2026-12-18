package com.eventbooking.service;

import com.eventbooking.dto.AddSeatsRequest;
import com.eventbooking.dto.EventRequest;
import com.eventbooking.dto.EventResponse;
import com.eventbooking.dto.EventSearchCriteria;
import com.eventbooking.entity.Event;
import com.eventbooking.entity.EventCategory;
import com.eventbooking.exception.ConflictException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private BookingRepository bookingRepository;

    private Clock clock;
    private EventService eventService;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC);
        eventService = new EventService(eventRepository, bookingRepository, clock);
    }

    @Test
    void createEventPersistsNewEventWhenCodeIsUnique() {
        EventRequest request = new EventRequest(
                "CONF-101",
                "Spring Summit",
                "Bengaluru Expo",
                EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 18, 0),
                new BigDecimal("49.99"),
                120
        );
        when(eventRepository.existsByCodeIgnoreCase("CONF-101")).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> {
            Event e = inv.getArgument(0);
            e.setId(1L);
            return e;
        });

        EventResponse response = eventService.createEvent(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.code()).isEqualTo("CONF-101");
        assertThat(response.category()).isEqualTo(EventCategory.CONFERENCE);
        assertThat(response.seatsAvailable()).isEqualTo(120);
    }

    @Test
    void createEventRejectsDuplicateCode() {
        EventRequest request = new EventRequest(
                "CONF-101",
                "Spring Summit",
                "Bengaluru Expo",
                EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 18, 0),
                new BigDecimal("49.99"),
                120
        );
        when(eventRepository.existsByCodeIgnoreCase("CONF-101")).thenReturn(true);

        assertThatThrownBy(() -> eventService.createEvent(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("code");

        verify(eventRepository, never()).save(any());
    }

    @Test
    void listUpcomingEventsUsesInjectedClock() {
        LocalDateTime now = LocalDateTime.now(clock);
        Event futureEvent = new Event(
                "ROCK-01",
                "Rock Night",
                "Arena",
                EventCategory.CONCERT,
                now.plusDays(3),
                new BigDecimal("80.00"),
                200
        );
        futureEvent.setId(5L);
        when(eventRepository.findByDateTimeAfterOrderByDateTimeAsc(now)).thenReturn(List.of(futureEvent));

        List<EventResponse> results = eventService.listUpcomingEvents();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).code()).isEqualTo("ROCK-01");
        verify(eventRepository).findByDateTimeAfterOrderByDateTimeAsc(now);
    }

    @Test
    void updateEventUpdatesFieldsWhenCodeDoesNotConflict() {
        Event existing = new Event(
                "OLD-01",
                "Old Name",
                "Old Venue",
                EventCategory.THEATRE,
                LocalDateTime.of(2026, 12, 25, 19, 0),
                new BigDecimal("30.00"),
                50
        );
        existing.setId(7L);
        when(eventRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByCodeIgnoreCaseAndIdNot("NEW-01", 7L)).thenReturn(false);
        when(eventRepository.save(existing)).thenReturn(existing);

        EventRequest update = new EventRequest(
                "NEW-01",
                "New Name",
                "New Venue",
                EventCategory.SPORTS,
                LocalDateTime.of(2026, 12, 26, 20, 0),
                new BigDecimal("45.00"),
                75
        );

        EventResponse response = eventService.updateEvent(7L, update);

        assertThat(response.code()).isEqualTo("NEW-01");
        assertThat(response.name()).isEqualTo("New Name");
        assertThat(response.category()).isEqualTo(EventCategory.SPORTS);
    }

    @Test
    void updateEventRejectsDuplicateCodeFromAnotherEvent() {
        Event existing = new Event(
                "OLD-01",
                "Old Name",
                "Old Venue",
                EventCategory.THEATRE,
                LocalDateTime.of(2026, 12, 25, 19, 0),
                new BigDecimal("30.00"),
                50
        );
        existing.setId(7L);
        when(eventRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByCodeIgnoreCaseAndIdNot("TAKEN-02", 7L)).thenReturn(true);

        EventRequest update = new EventRequest(
                "TAKEN-02",
                "Name",
                "Venue",
                EventCategory.THEATRE,
                LocalDateTime.of(2026, 12, 25, 19, 0),
                new BigDecimal("30.00"),
                50
        );

        assertThatThrownBy(() -> eventService.updateEvent(7L, update))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("code");
    }

    @Test
    void deleteEventThrowsNotFoundWhenMissing() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.deleteEvent(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteEventRejectsWhenBookingsExist() {
        Event existing = new Event(
                "EVT-1", "Show", "Hall", EventCategory.CONCERT,
                LocalDateTime.of(2026, 12, 25, 19, 0), new BigDecimal("30.00"), 50);
        existing.setId(4L);
        when(eventRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByEventId(4L)).thenReturn(true);

        assertThatThrownBy(() -> eventService.deleteEvent(4L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("existing bookings");

        verify(eventRepository, never()).delete(any(Event.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchEventsDelegatesSpecificationAndSortToRepository() {
        Event event = new Event(
                "ROCK-02",
                "Indie Fest",
                "City Park",
                EventCategory.CONCERT,
                LocalDateTime.of(2026, 12, 22, 18, 0),
                new BigDecimal("40.00"),
                100
        );
        event.setId(8L);
        when(eventRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(event));

        EventSearchCriteria criteria = new EventSearchCriteria(
                "indie", "park", EventCategory.CONCERT, null, null,
                new BigDecimal("20.00"), new BigDecimal("60.00"));

        List<EventResponse> results = eventService.searchEvents(criteria);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).code()).isEqualTo("ROCK-02");
        verify(eventRepository).findAll(any(Specification.class), eq(Sort.by(Sort.Direction.ASC, "dateTime")));
    }

    @Test
    void addSeatsIncreasesAvailableSeats() {
        Event event = new Event(
                "SEAT-01",
                "Seat Event",
                "Hall",
                EventCategory.CONCERT,
                LocalDateTime.of(2026, 12, 22, 18, 0),
                new BigDecimal("40.00"),
                10
        );
        event.setId(3L);
        when(eventRepository.findById(3L)).thenReturn(Optional.of(event));
        when(eventRepository.save(event)).thenReturn(event);

        EventResponse response = eventService.addSeats(3L, new AddSeatsRequest(5));

        assertThat(response.seatsAvailable()).isEqualTo(15);
    }

    @Test
    void addSeatsRejectsNonPositiveCount() {
        assertThatThrownBy(() -> eventService.addSeats(3L, new AddSeatsRequest(0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("whole number >= 1");
    }

    @Test
    void addSeatsRejectsMoreThanFiveSeats() {
        assertThatThrownBy(() -> eventService.addSeats(3L, new AddSeatsRequest(6)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("5");

        verify(eventRepository, never()).save(any());
    }
}
