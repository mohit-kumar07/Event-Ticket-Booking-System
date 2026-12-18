package com.eventbooking.service;

import com.eventbooking.dto.BookTicketsRequest;
import com.eventbooking.dto.BookingResponse;
import com.eventbooking.entity.*;
import com.eventbooking.exception.ConflictException;
import com.eventbooking.exception.ForbiddenException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    private Clock clock;
    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC);
        bookingService = new BookingService(bookingRepository, eventRepository, userRepository, clock);
    }

    @Test
    void bookTicketsCreatesConfirmedBookingAndDecrementsSeats() {
        User user = new User("Alice", "alice@example.com", "hash", Role.USER);
        user.setId(1L);
        Event event = new Event(
                "CONF-1", "Tech Conf", "Hall A", EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 14, 0), new BigDecimal("50.00"), 10);
        event.setId(2L);

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(100L);
            return b;
        });

        BookingResponse response = bookingService.bookTickets(2L, "alice@example.com", new BookTicketsRequest(3));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.tickets()).isEqualTo(3);
        assertThat(response.totalPrice()).isEqualByComparingTo("150.00");
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(response.bookedAt()).isEqualTo(LocalDateTime.now(clock));
        assertThat(event.getSeatsAvailable()).isEqualTo(7);

        ArgumentCaptor<Booking> captor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(captor.getValue().getEvent()).isSameAs(event);
    }

    @Test
    void bookTicketsRejectsTicketCountLessThanOneWithoutChangingSeats() {
        assertThatThrownBy(() -> bookingService.bookTickets(2L, "alice@example.com", new BookTicketsRequest(0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(">= 1");

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookTicketsAllowsMaximumFiveTickets() {
        User user = new User("Alice", "alice@example.com", "hash", Role.USER);
        Event event = new Event(
                "CONF-1", "Tech Conf", "Hall A", EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 14, 0), new BigDecimal("50.00"), 10);
        event.setId(2L);

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(101L);
            return b;
        });

        BookingResponse response = bookingService.bookTickets(2L, "alice@example.com", new BookTicketsRequest(5));

        assertThat(response.tickets()).isEqualTo(5);
        assertThat(event.getSeatsAvailable()).isEqualTo(5);
    }

    @Test
    void bookTicketsRejectsMoreThanFiveTicketsWithoutChangingSeats() {
        assertThatThrownBy(() -> bookingService.bookTickets(2L, "alice@example.com", new BookTicketsRequest(6)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("5");

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookTicketsRejectsInsufficientSeatsWithoutChangingSeats() {
        User user = new User("Alice", "alice@example.com", "hash", Role.USER);
        Event event = new Event(
                "CONF-1", "Tech Conf", "Hall A", EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 14, 0), new BigDecimal("50.00"), 2);
        event.setId(2L);

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.bookTickets(2L, "alice@example.com", new BookTicketsRequest(5)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("seats");

        assertThat(event.getSeatsAvailable()).isEqualTo(2);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookTicketsRejectsPastEventWithoutChangingSeats() {
        User user = new User("Alice", "alice@example.com", "hash", Role.USER);
        Event pastEvent = new Event(
                "PAST-1", "Past Show", "Hall A", EventCategory.CONCERT,
                LocalDateTime.of(2026, 12, 12, 9, 0), new BigDecimal("50.00"), 10);
        pastEvent.setId(2L);

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(pastEvent));

        assertThatThrownBy(() -> bookingService.bookTickets(2L, "alice@example.com", new BookTicketsRequest(2)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("past");

        assertThat(pastEvent.getSeatsAvailable()).isEqualTo(10);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookTicketsThrowsNotFoundWhenEventMissing() {
        User user = new User("Alice", "alice@example.com", "hash", Role.USER);
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.bookTickets(999L, "alice@example.com", new BookTicketsRequest(1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getMyBookingsReturnsLoggedInUsersBookings() {
        User user = new User("Alice", "alice@example.com", "hash", Role.USER);
        user.setId(1L);
        Event event = new Event(
                "CONF-1", "Tech Conf", "Hall A", EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 14, 0), new BigDecimal("50.00"), 10);
        event.setId(2L);
        Booking booking = new Booking(user, event, 2, new BigDecimal("100.00"),
                LocalDateTime.now(clock), BookingStatus.CONFIRMED);
        booking.setId(11L);

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(bookingRepository.findByUserIdOrderByBookedAtDesc(1L)).thenReturn(List.of(booking));

        List<BookingResponse> responses = bookingService.getMyBookings("alice@example.com");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).id()).isEqualTo(11L);
        assertThat(responses.get(0).totalPrice()).isEqualByComparingTo("100.00");
    }

    @Test
    void cancelBookingSetsCancelledAndRestoresSeatsForOwnerBeforeEventStarts() {
        User owner = new User("Alice", "alice@example.com", "hash", Role.USER);
        owner.setId(1L);
        Event event = new Event(
                "CONF-1", "Tech Conf", "Hall A", EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 14, 0), new BigDecimal("50.00"), 7);
        event.setId(2L);
        Booking booking = new Booking(owner, event, 3, new BigDecimal("150.00"),
                LocalDateTime.of(2026, 12, 12, 9, 0), BookingStatus.CONFIRMED);
        booking.setId(15L);

        when(bookingRepository.findWithDetailsById(15L)).thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(booking)).thenReturn(booking);

        BookingResponse response = bookingService.cancelBooking(15L, "alice@example.com");

        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(event.getSeatsAvailable()).isEqualTo(10);
    }

    @Test
    void cancelBookingRejectsNonOwnerWithForbidden() {
        User owner = new User("Alice", "alice@example.com", "hash", Role.USER);
        Event event = new Event(
                "CONF-1", "Tech Conf", "Hall A", EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 14, 0), new BigDecimal("50.00"), 7);
        Booking booking = new Booking(owner, event, 3, new BigDecimal("150.00"),
                LocalDateTime.of(2026, 12, 12, 9, 0), BookingStatus.CONFIRMED);
        booking.setId(15L);

        when(bookingRepository.findWithDetailsById(15L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(15L, "bob@example.com"))
                .isInstanceOf(ForbiddenException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(event.getSeatsAvailable()).isEqualTo(7);
    }

    @Test
    void cancelBookingRejectsAlreadyCancelledBooking() {
        User owner = new User("Alice", "alice@example.com", "hash", Role.USER);
        Event event = new Event(
                "CONF-1", "Tech Conf", "Hall A", EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 20, 14, 0), new BigDecimal("50.00"), 10);
        Booking booking = new Booking(owner, event, 3, new BigDecimal("150.00"),
                LocalDateTime.of(2026, 12, 12, 9, 0), BookingStatus.CANCELLED);
        booking.setId(15L);

        when(bookingRepository.findWithDetailsById(15L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(15L, "alice@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already cancelled");
        assertThat(event.getSeatsAvailable()).isEqualTo(10);
    }

    @Test
    void cancelBookingRejectsAfterEventHasStarted() {
        User owner = new User("Alice", "alice@example.com", "hash", Role.USER);
        Event startedEvent = new Event(
                "CONF-1", "Tech Conf", "Hall A", EventCategory.CONFERENCE,
                LocalDateTime.of(2026, 12, 12, 10, 0), new BigDecimal("50.00"), 7);
        Booking booking = new Booking(owner, startedEvent, 3, new BigDecimal("150.00"),
                LocalDateTime.of(2026, 12, 11, 9, 0), BookingStatus.CONFIRMED);
        booking.setId(15L);

        when(bookingRepository.findWithDetailsById(15L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(15L, "alice@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("started");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(startedEvent.getSeatsAvailable()).isEqualTo(7);
    }
}
