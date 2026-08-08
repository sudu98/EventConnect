package com.project.eventconnect.modules.event.dto.request;

import com.project.eventconnect.modules.event.enums.EventStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Filters for the public event catalogue. Every field is optional; a null means
 * "do not narrow on this".
 */
public record EventSearchCriteria(
        String search,
        Long categoryId,
        Long venueId,
        String city,
        EventStatus status,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        LocalDateTime from,
        LocalDateTime to
) {
    public static EventSearchCriteria none() {
        return new EventSearchCriteria(null, null, null, null, null, null, null, null, null);
    }

    /**
     * True when nothing narrows the result set. Only this case is cacheable —
     * caching every filter combination would blow up the key space.
     */
    public boolean isEmpty() {
        return (search == null || search.isBlank())
                && categoryId == null
                && venueId == null
                && (city == null || city.isBlank())
                && status == null
                && minPrice == null
                && maxPrice == null
                && from == null
                && to == null;
    }
}
