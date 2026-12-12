package com.eventbooking.dto;

import com.eventbooking.entity.EventCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Filter criteria for searching events.
 */
public record EventSearchCriteria(
        String name,
        String venue,
        EventCategory category,
        LocalDateTime dateFrom,
        LocalDateTime dateTo,
        BigDecimal minPrice,
        BigDecimal maxPrice
) {
    public static EventSearchCriteria fromParams(
            String name,
            String venue,
            String category,
            String dateFrom,
            String dateTo,
            BigDecimal minPrice,
            BigDecimal maxPrice) {
        EventCategory parsedCategory = (category == null || category.isBlank())
                ? null
                : EventCategory.fromValue(category);
        return new EventSearchCriteria(
                name,
                venue,
                parsedCategory,
                parseDateBound(dateFrom, false),
                parseDateBound(dateTo, true),
                minPrice,
                maxPrice
        );
    }

    private static LocalDateTime parseDateBound(String raw, boolean endOfDay) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        try {
            return LocalDateTime.parse(trimmed);
        } catch (DateTimeParseException ignored) {
            try {
                LocalDate date = LocalDate.parse(trimmed);
                return endOfDay ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("Invalid date format: " + raw + ". Use ISO date or date-time.");
            }
        }
    }
}
