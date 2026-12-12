package com.eventbooking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for booking tickets to an event.
 */
public record BookTicketsRequest(
        @NotNull(message = "Ticket count is required")
        @Min(value = 1, message = "Ticket count must be a whole number >= 1")
        Integer tickets
) {
}
