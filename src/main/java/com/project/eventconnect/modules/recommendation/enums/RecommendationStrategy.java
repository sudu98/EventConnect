package com.project.eventconnect.modules.recommendation.enums;

/**
 * How a given score was arrived at.
 *
 * <p>Returned alongside every recommendation so the UI can explain itself and
 * so the quality of a suggestion is legible: a {@code HYBRID_CF} score rests on
 * far more evidence than a {@code GLOBAL_POPULARITY} one.
 */
public enum RecommendationStrategy {

    /** Neighbours' opinions of this exact event, weighted by how much they agree with you. */
    USER_BASED_CF,

    /** Your own ratings, transferred through item-item similarity. */
    ITEM_BASED_CF,

    /** Both of the above, blended. */
    HYBRID_CF,

    /** Nobody has rated this event yet — the neighbourhood's taste for its category was used instead. */
    CATEGORY_AFFINITY,

    /** As above, bridged through the organizer when the category yielded nothing. */
    ORGANIZER_AFFINITY,

    /** No usable neighbourhood: the category's Bayesian-damped average rating. */
    CATEGORY_POPULARITY,

    /** Last resort — the event's own damped average, or the global mean. */
    GLOBAL_POPULARITY
}
