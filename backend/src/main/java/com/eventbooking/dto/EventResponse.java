package com.eventbooking.dto;

import com.eventbooking.entity.Event;
import com.eventbooking.entity.EventCategory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Public representation of an event returned by API endpoints.
 */
public record EventResponse(
        Long id,
        String code,
        String name,
        String venue,
        EventCategory category,
        LocalDateTime dateTime,
        BigDecimal price,
        int seatsAvailable
) {
    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getCode(),
                event.getName(),
                event.getVenue(),
                event.getCategory(),
                event.getDateTime(),
                event.getPrice(),
                event.getSeatsAvailable()
        );
    }
}
