package com.eventbooking.repository;

import com.eventbooking.dto.EventSearchCriteria;
import com.eventbooking.entity.Event;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic JPA {@link Specification} builder for filtering events by search criteria.
 */
public final class EventSpecifications {

    private EventSpecifications() {
    }

    public static Specification<Event> withCriteria(EventSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (hasText(criteria.name())) {
                predicates.add(cb.like(cb.lower(root.get("name")), likePattern(criteria.name())));
            }
            if (hasText(criteria.venue())) {
                predicates.add(cb.like(cb.lower(root.get("venue")), likePattern(criteria.venue())));
            }
            if (criteria.category() != null) {
                predicates.add(cb.equal(root.get("category"), criteria.category()));
            }
            if (criteria.dateFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dateTime"), criteria.dateFrom()));
            }
            if (criteria.dateTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dateTime"), criteria.dateTo()));
            }
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), criteria.maxPrice()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String likePattern(String raw) {
        return "%" + raw.trim().toLowerCase() + "%";
    }
}
