package com.eventbooking.service;

import com.eventbooking.dto.BookTicketsRequest;
import com.eventbooking.dto.BookingResponse;
import org.springframework.stereotype.Service;

/**
 * Application service managing ticket bookings and cancellations.
 */
@Service
public class BookingService {

    public BookingResponse bookTickets(Long eventId, String userEmail, BookTicketsRequest request) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
