package com.project.eventconnect.modules.recommendation.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Tunables for the collaborative filtering engine, overridable under the
 * {@code app.recommendation.*} prefix.
 *
 * <p>The defaults are sized for a young catalogue with a sparse rating matrix,
 * which is the regime this platform actually operates in. Textbook values from
 * the MovieLens literature (neighbourhoods of hundreds, significance thresholds
 * of 50 co-rated items) assume a density this data does not have and would
 * silently zero out every similarity.
 */
@Component
@ConfigurationProperties(prefix = "app.recommendation")
@Getter
@Setter
public class RecommendationProperties {

    /** Top-K similar users retained per target user. */
    private int neighbourhoodSize = 50;

    /** Top-K similar items retained when predicting one candidate. */
    private int itemNeighbourhoodSize = 30;

    /** Below this many co-rated items, a similarity is treated as noise. */
    private int minCoRatedItems = 2;

    /**
     * Overlap at which a similarity is fully trusted. Below it, similarities
     * are scaled by {@code overlap / significanceThreshold} — Herlocker's
     * significance weighting, which stops two users who happen to agree on a
     * single event from looking like twins.
     */
    private int significanceThreshold = 8;

    /** Similarities at or below this are dropped rather than carried as near-zero weights. */
    private double minSimilarity = 0.05;

    /** Blend weight for the user-based half of a hybrid prediction; the item-based half gets the rest. */
    private double userBasedWeight = 0.5;

    /** Larger values demand more accumulated similarity before confidence approaches 1. */
    private double confidenceShrinkage = 2.0;

    /** Confidence multiplier applied when a score came from metadata-bridged affinity rather than direct CF. */
    private double affinityConfidencePenalty = 0.5;

    /** Ceiling on the confidence a pure popularity fallback may claim. */
    private double popularityConfidenceCap = 0.25;

    /** The {@code m} term of the Bayesian weighted rating — how many votes an event needs to outweigh the global mean. */
    private double bayesianMinimumVotes = 5.0;

    private double minScore = 1.0;

    private double maxScore = 5.0;

    /** How many recommendations an endpoint returns when the caller does not say. */
    private int defaultLimit = 10;

    /** Ceiling on results per request, whatever the caller asks for. */
    private int maxLimit = 50;

    /** Hard ceiling on candidate events scored per request, newest-first. */
    private int maxCandidates = 500;
}
