package com.eventbooking.service;

import com.eventbooking.dto.BookTicketsRequest;
import com.eventbooking.dto.BookingResponse;
import com.eventbooking.entity.Booking;
import com.eventbooking.entity.BookingStatus;
import com.eventbooking.entity.Event;
import com.eventbooking.entity.User;
import com.eventbooking.exception.ConflictException;
import com.eventbooking.exception.ForbiddenException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Application service managing transactional ticket bookings and cancellations.
 */
@Service
public class BookingService {

    public static final int MAX_TICKETS_PER_BOOKING = 5;

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public BookingService(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            UserRepository userRepository,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public BookingResponse bookTickets(Long eventId, String userEmail, BookTicketsRequest request) {
        int tickets = validateTicketCount(request);
        User user = findUserOrThrow(userEmail);

        // Pessimistic write lock guards against concurrent overselling inside the transaction.
        Event event = lockEventOrThrow(eventId);

        LocalDateTime now = LocalDateTime.now(clock);
        validateBookable(event, tickets, now);

        event.setSeatsAvailable(event.getSeatsAvailable() - tickets);
        BigDecimal totalPrice = event.getPrice().multiply(BigDecimal.valueOf(tickets));

        Booking booking = new Booking(user, event, tickets, totalPrice, now, BookingStatus.CONFIRMED);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(String userEmail) {
        User user = findUserOrThrow(userEmail);
        return bookingRepository.findByUserIdOrderByBookedAtDesc(user.getId()).stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findWithDetailsById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        LocalDateTime now = LocalDateTime.now(clock);
        validateCancellable(booking, userEmail, now);

        Event event = lockEventOrThrow(booking.getEvent().getId());
        booking.setStatus(BookingStatus.CANCELLED);
        event.setSeatsAvailable(event.getSeatsAvailable() + booking.getTickets());
        return BookingResponse.from(bookingRepository.save(booking));
    }

    private int validateTicketCount(BookTicketsRequest request) {
        if (request == null || request.tickets() == null || request.tickets() < 1) {
            throw new IllegalArgumentException("Ticket count must be a whole number >= 1");
        }
        if (request.tickets() > MAX_TICKETS_PER_BOOKING) {
            throw new IllegalArgumentException("Ticket count cannot exceed " + MAX_TICKETS_PER_BOOKING);
        }
        return request.tickets();
    }

    private void validateBookable(Event event, int tickets, LocalDateTime now) {
        if (!event.getDateTime().isAfter(now)) {
            throw new ConflictException("Cannot book tickets for a past or already started event");
        }
        if (tickets > event.getSeatsAvailable()) {
            throw new ConflictException(
                    "Not enough seats available. Requested: " + tickets + ", available: " + event.getSeatsAvailable());
        }
    }

    private void validateCancellable(Booking booking, String userEmail, LocalDateTime now) {
        if (!booking.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new ForbiddenException("Only the booking owner can cancel this booking");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Booking is already cancelled");
        }
        if (!booking.getEvent().getDateTime().isAfter(now)) {
            throw new ConflictException("Cannot cancel a booking after the event has started");
        }
    }

    private Event lockEventOrThrow(Long eventId) {
        return eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
    }

    private User findUserOrThrow(String userEmail) {
        return userRepository.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));
    }
}
