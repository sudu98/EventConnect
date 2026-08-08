package com.project.eventconnect.modules.rating.dto.projection;

/**
 * Aggregate rating figures for one event, read straight from the database so
 * the summary endpoint never has to materialise every rating row.
 */
public record EventRatingStats(
        Long eventId,
        Double averageScore,
        Long totalRatings
) {
}
