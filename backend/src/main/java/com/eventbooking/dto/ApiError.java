package com.eventbooking.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Consistent error body returned by {@link com.eventbooking.exception.GlobalExceptionHandler}.
 */
public record ApiError(
        int status,
        String error,
        String message,
        Instant timestamp,
        Map<String, String> fieldErrors
) {
    public static ApiError of(int status, String error, String message, Instant timestamp) {
        return new ApiError(status, error, message, timestamp, Map.of());
    }
}
