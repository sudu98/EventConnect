package com.project.eventconnect.modules.recommendation.engine;

import com.project.eventconnect.modules.recommendation.enums.RecommendationStrategy;

/**
 * The engine's verdict on one candidate event.
 *
 * @param eventId               the event scored
 * @param score                 predicted rating on the same 1..5 scale attendees use
 * @param confidence            0..1 — how much evidence stands behind the score,
 *                              not how high the score is. A 4.9 backed by two
 *                              loosely correlated neighbours is worth less than
 *                              a 4.1 backed by thirty tight ones
 * @param strategy              which path produced the score
 * @param support               number of signals that contributed
 * @param topContributorEventId the rated event that pulled hardest on an
 *                              item-based score, for "because you liked X"
 *                              copy; null when the strategy has no such anchor
 */
public record Prediction(
        Long eventId,
        double score,
        double confidence,
        RecommendationStrategy strategy,
        int support,
        Long topContributorEventId
) {
}
