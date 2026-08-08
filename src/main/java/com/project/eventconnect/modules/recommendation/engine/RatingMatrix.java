package com.project.eventconnect.modules.recommendation.engine;

import com.project.eventconnect.modules.rating.dto.projection.RatingSignal;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * The user-item rating matrix, held in memory for the duration of one
 * recommendation request.
 *
 * <p>Stored twice — by user and by item — because collaborative filtering walks
 * it from both directions: user-based similarity needs "everything this person
 * rated", item-based similarity needs "everyone who rated this event". Keeping
 * both indexes turns each lookup into a hash hit instead of a scan.
 *
 * <p>Only <em>rated</em> events appear here. Upcoming events, which by
 * definition nobody has rated, are supplied separately as
 * {@link CandidateEvent}s.
 *
 * <p>Immutable once built, so a single instance can be shared across the
 * scoring of every candidate without defensive copying.
 */
public final class RatingMatrix {

    /** Used as the global mean when there is nothing to average — the midpoint of a 1..5 scale. */
    private static final double NEUTRAL_SCORE = 3.0;

    private final Map<Long, Map<Long, Double>> ratingsByUser;
    private final Map<Long, Map<Long, Double>> ratingsByItem;
    private final Map<Long, Double> userMeans;
    private final Map<Long, Long> itemCategory;
    private final Map<Long, Long> itemOrganizer;
    /** categoryId -> {sum of scores, number of scores} across every rated event in it. */
    private final Map<Long, double[]> categoryTotals;
    private final double globalMean;

    private RatingMatrix(Map<Long, Map<Long, Double>> ratingsByUser,
                         Map<Long, Map<Long, Double>> ratingsByItem,
                         Map<Long, Double> userMeans,
                         Map<Long, Long> itemCategory,
                         Map<Long, Long> itemOrganizer,
                         Map<Long, double[]> categoryTotals,
                         double globalMean) {
        this.ratingsByUser = ratingsByUser;
        this.ratingsByItem = ratingsByItem;
        this.userMeans = userMeans;
        this.itemCategory = itemCategory;
        this.itemOrganizer = itemOrganizer;
        this.categoryTotals = categoryTotals;
        this.globalMean = globalMean;
    }

    public static RatingMatrix build(Collection<RatingSignal> signals) {
        Map<Long, Map<Long, Double>> byUser = new HashMap<>();
        Map<Long, Map<Long, Double>> byItem = new HashMap<>();
        Map<Long, Long> categories = new HashMap<>();
        Map<Long, Long> organizers = new HashMap<>();

        double total = 0.0;
        int count = 0;

        if (signals != null) {
            for (RatingSignal signal : signals) {
                if (signal == null
                        || signal.attendeeId() == null
                        || signal.eventId() == null
                        || signal.score() == null) {
                    continue;
                }
                double score = signal.score();
                // The (event, attendee) unique constraint means put() can never
                // silently discard a second, different opinion here.
                byUser.computeIfAbsent(signal.attendeeId(), k -> new HashMap<>())
                        .put(signal.eventId(), score);
                byItem.computeIfAbsent(signal.eventId(), k -> new HashMap<>())
                        .put(signal.attendeeId(), score);

                if (signal.categoryId() != null) {
                    categories.put(signal.eventId(), signal.categoryId());
                }
                if (signal.organizerId() != null) {
                    organizers.put(signal.eventId(), signal.organizerId());
                }
                total += score;
                count++;
            }
        }

        double globalMean = count == 0 ? NEUTRAL_SCORE : total / count;

        Map<Long, Double> means = new HashMap<>();
        byUser.forEach((userId, ratings) -> means.put(userId, mean(ratings.values(), globalMean)));

        Map<Long, double[]> categoryTotals = new HashMap<>();
        byItem.forEach((itemId, raters) -> {
            Long category = categories.get(itemId);
            if (category == null) {
                return;
            }
            double[] agg = categoryTotals.computeIfAbsent(category, k -> new double[2]);
            for (double score : raters.values()) {
                agg[0] += score;
                agg[1]++;
            }
        });

        return new RatingMatrix(byUser, byItem, means, categories, organizers, categoryTotals, globalMean);
    }

    private static double mean(Collection<Double> values, double fallback) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(fallback);
    }

    /** Event id -> score for one attendee. Empty for an attendee who has never rated. */
    public Map<Long, Double> ratingsOf(long userId) {
        return Collections.unmodifiableMap(ratingsByUser.getOrDefault(userId, Map.of()));
    }

    /** Attendee id -> score for one event. Empty for an event nobody has rated. */
    public Map<Long, Double> ratersOf(long eventId) {
        return Collections.unmodifiableMap(ratingsByItem.getOrDefault(eventId, Map.of()));
    }

    /**
     * An attendee's average score. Every prediction is expressed as a deviation
     * from this, which is what cancels out the difference between a generous
     * rater and a harsh one.
     */
    public double meanOf(long userId) {
        return userMeans.getOrDefault(userId, globalMean);
    }

    public double globalMean() {
        return globalMean;
    }

    public Long categoryOf(long eventId) {
        return itemCategory.get(eventId);
    }

    public Long organizerOf(long eventId) {
        return itemOrganizer.get(eventId);
    }

    /** {sum, count} of every rating on every event in this category, or null if unseen. */
    public double[] categoryTotals(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        double[] totals = categoryTotals.get(categoryId);
        return totals == null ? null : new double[]{totals[0], totals[1]};
    }

    public boolean hasRatings(long eventId) {
        return ratingsByItem.containsKey(eventId);
    }

    public Set<Long> ratedEventIds() {
        return Collections.unmodifiableSet(ratingsByItem.keySet());
    }

    public boolean isEmpty() {
        return ratingsByUser.isEmpty();
    }

    public int userCount() {
        return ratingsByUser.size();
    }

    public int eventCount() {
        return ratingsByItem.size();
    }
}
