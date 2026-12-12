package com.eventbooking.dto;

import com.eventbooking.entity.EventCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Request payload for creating or updating an event.
 */
public record EventRequest(
        @NotBlank(message = "Event code is required")
        String code,

        @NotBlank(message = "Event name is required")
        String name,

        @NotBlank(message = "Venue is required")
        String venue,

        @NotNull(message = "Category is required")
        EventCategory category,

        @NotNull(message = "Date and time are required")
        LocalDateTime dateTime,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.00", message = "Price must be zero or positive")
        BigDecimal price,

        @NotNull(message = "Seats available is required")
        @Min(value = 0, message = "Seats available cannot be negative")
        Integer seatsAvailable
) {
}
