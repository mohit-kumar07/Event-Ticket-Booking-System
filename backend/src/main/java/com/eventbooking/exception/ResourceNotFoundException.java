package com.eventbooking.exception;

/**
 * Thrown when a requested entity does not exist (HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
