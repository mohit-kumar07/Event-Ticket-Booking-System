package com.eventbooking.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Supported categories for events.
 */
public enum EventCategory {
    CONCERT,
    CONFERENCE,
    SPORTS,
    THEATRE;

    @JsonValue
    public String toJson() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static EventCategory fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Event category cannot be blank");
        }
        return switch (value.trim().toLowerCase()) {
            case "concert" -> CONCERT;
            case "conference" -> CONFERENCE;
            case "sports" -> SPORTS;
            case "theatre" -> THEATRE;
            default -> throw new IllegalArgumentException("Invalid event category: " + value);
        };
    }
}
