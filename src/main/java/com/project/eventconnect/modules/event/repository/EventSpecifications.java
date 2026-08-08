package com.project.eventconnect.modules.event.repository;

import com.project.eventconnect.modules.event.dto.request.EventSearchCriteria;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.event.enums.EventStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class EventSpecifications {

    private EventSpecifications() {
    }

    /**
     * Builds the catalogue query. CLOSED events are excluded unconditionally —
     * that baseline matches what the unfiltered listing has always returned.
     */
    public static Specification<Event> matching(EventSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.notEqual(root.get("status"), EventStatus.CLOSED));

            if (criteria.search() != null && !criteria.search().isBlank()) {
                String like = "%" + criteria.search().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            if (criteria.categoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), criteria.categoryId()));
            }
            if (criteria.venueId() != null) {
                predicates.add(cb.equal(root.get("venue").get("id"), criteria.venueId()));
            }
            if (criteria.city() != null && !criteria.city().isBlank()) {
                // Matches Venue.city, which is a real column — more reliable than
                // parsing a city out of the free-text address.
                predicates.add(cb.equal(
                        cb.lower(root.get("venue").get("city")),
                        criteria.city().trim().toLowerCase(Locale.ROOT)));
            }
            if (criteria.status() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.status()));
            }
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("basePrice"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("basePrice"), criteria.maxPrice()));
            }
            if (criteria.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startDateTime"), criteria.from()));
            }
            if (criteria.to() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("startDateTime"), criteria.to()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
