package com.eventbooking.dto;

import com.eventbooking.entity.EventCategory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
}
