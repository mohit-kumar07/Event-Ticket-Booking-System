package com.eventbooking.exception;

/**
 * Thrown when an operation violates a uniqueness or state conflict rule (HTTP 409).
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
