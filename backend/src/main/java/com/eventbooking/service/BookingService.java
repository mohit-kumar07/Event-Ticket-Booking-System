package com.eventbooking.service;

import com.eventbooking.dto.BookTicketsRequest;
import com.eventbooking.dto.BookingResponse;
import com.eventbooking.entity.Booking;
import com.eventbooking.entity.BookingStatus;
import com.eventbooking.entity.Event;
import com.eventbooking.entity.User;
import com.eventbooking.exception.ConflictException;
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
        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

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
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private int validateTicketCount(BookTicketsRequest request) {
        if (request == null || request.tickets() == null || request.tickets() < 1) {
            throw new IllegalArgumentException("Ticket count must be a whole number >= 1");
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

    private User findUserOrThrow(String userEmail) {
        return userRepository.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));
    }
}
