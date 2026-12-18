package com.eventbooking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for adding seats to an existing event.
 */
public record AddSeatsRequest(
        @NotNull(message = "Seats count is required")
        @Min(value = 1, message = "Seats must be a whole number >= 1")
        @Max(value = 5, message = "Seats to add cannot exceed 5")
        Integer seats
) {
}
