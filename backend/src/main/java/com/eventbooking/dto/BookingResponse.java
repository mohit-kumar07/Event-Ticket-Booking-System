package com.eventbooking.dto;

import com.eventbooking.entity.Booking;
import com.eventbooking.entity.BookingStatus;
import com.eventbooking.entity.Event;
import com.eventbooking.entity.EventCategory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Public representation of a user's booking returned by API endpoints.
 */
public record BookingResponse(
        Long id,
        Long eventId,
        String eventCode,
        String eventName,
        String eventVenue,
        EventCategory eventCategory,
        LocalDateTime eventDateTime,
        BigDecimal unitPrice,
        int tickets,
        BigDecimal totalPrice,
        LocalDateTime bookedAt,
        BookingStatus status
) {
    public static BookingResponse from(Booking booking) {
        Event event = booking.getEvent();
        BigDecimal unitPrice = booking.getTickets() > 0
                ? booking.getTotalPrice().divide(BigDecimal.valueOf(booking.getTickets()), 2, RoundingMode.HALF_UP)
                : event.getPrice();
        return new BookingResponse(
                booking.getId(),
                event.getId(),
                event.getCode(),
                event.getName(),
                event.getVenue(),
                event.getCategory(),
                event.getDateTime(),
                unitPrice,
                booking.getTickets(),
                booking.getTotalPrice(),
                booking.getBookedAt(),
                booking.getStatus()
        );
    }
}
