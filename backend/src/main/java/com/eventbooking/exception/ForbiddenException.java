package com.eventbooking.exception;

/**
 * Thrown when an authenticated user is not permitted to perform an action (HTTP 403).
 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
