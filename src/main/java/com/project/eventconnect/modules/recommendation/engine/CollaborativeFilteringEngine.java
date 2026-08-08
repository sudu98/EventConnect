package com.project.eventconnect.modules.recommendation.engine;

import com.project.eventconnect.modules.recommendation.config.RecommendationProperties;
import com.project.eventconnect.modules.recommendation.enums.RecommendationStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongPredicate;

/**
 * Neighbourhood-based collaborative filtering over the event rating matrix.
 *
 * <h2>What it computes</h2>
 * <p>Two classical models, blended:
 *
 * <p><b>User-based CF.</b> Similarity between attendees is Pearson correlation
 * over the events they both rated:
 * <pre>
 *   sim(u,v) = Σ (r_ui − r̄_u)(r_vi − r̄_v)
 *              ─────────────────────────────────
 *              √Σ(r_ui − r̄_u)² · √Σ(r_vi − r̄_v)²
 * </pre>
 * Mean-centring is what makes this work across raters with different habits: a
 * user who never awards below 4 and one who never awards above 3 can still be
 * recognised as agreeing, because only their deviations are compared.
 *
 * <p>A raw correlation over two co-rated events is almost always ±1 and means
 * nothing, so every similarity is scaled by
 * {@code min(overlap, significanceThreshold) / significanceThreshold}
 * (Herlocker's significance weighting). Coincidence is thereby discounted
 * rather than mistaken for taste.
 *
 * <p>The prediction is a mean-centred weighted sum over the top-K neighbours:
 * <pre>
 *   pred(u,i) = r̄_u + Σ sim(u,v)·(r_vi − r̄_v) / Σ |sim(u,v)|
 * </pre>
 *
 * <p><b>Item-based CF.</b> Similarity between events uses adjusted cosine —
 * cosine over ratings that have each been centred on <em>the rating user's</em>
 * mean, so an event does not look popular merely because generous raters found
 * it:
 * <pre>
 *   sim(i,j) = Σ_u (r_ui − r̄_u)(r_uj − r̄_u)
 *              ───────────────────────────────────
 *              √Σ_u(r_ui − r̄_u)² · √Σ_u(r_uj − r̄_u)²
 * </pre>
 *
 * <h2>The cold-item problem, and what is done about it</h2>
 * <p>Textbook CF assumes items accumulate ratings and then get recommended. An
 * event platform inverts that: the events worth recommending are precisely the
 * ones that have not happened, and so have zero ratings. Pure CF scores every
 * such event at exactly nothing.
 *
 * <p>So when a candidate has no ratings of its own, the engine transfers the
 * neighbourhood's verdict through the event's category (then its organizer):
 * the similarity-weighted mean deviation that similar attendees showed toward
 * <em>other</em> events of that kind. The neighbours are still found purely by
 * collaborative filtering — only the bridge from them to an unrated event is
 * content-based. Such scores are marked {@link RecommendationStrategy#CATEGORY_AFFINITY}
 * or {@link RecommendationStrategy#ORGANIZER_AFFINITY} and carry a confidence
 * penalty, so a caller can tell a genuine CF prediction from a bridged one.
 *
 * <p>With no neighbourhood at all — a brand-new attendee — the engine falls
 * back to a Bayesian weighted rating, which pulls thinly-rated events toward
 * the global mean instead of letting a single 5-star review top the list:
 * <pre>
 *   WR = (v/(v+m))·R + (m/(v+m))·C
 * </pre>
 *
 * <h2>Cost</h2>
 * <p>Similarities are computed on demand rather than materialised as an N×N
 * matrix, and only over users who share at least one rated event with the
 * target — so the work scales with the target's neighbourhood, not with the
 * whole user base. Results are cached by the calling service; see
 * {@link com.project.eventconnect.modules.recommendation.service.RecommendationServiceImpl}.
 *
 * <p>Stateless and free of Spring or JPA concerns beyond its injected
 * configuration, so the mathematics can be unit tested directly.
 */
@Component
@RequiredArgsConstructor
public class CollaborativeFilteringEngine {

    /** Below this, a denominator is treated as zero rather than divided by. */
    private static final double EPSILON = 1e-9;

    private final RecommendationProperties properties;

    /**
     * Scores every candidate for one attendee.
     *
     * <p>Always returns a prediction per candidate — the strategy field records
     * how far the engine had to fall back, so callers can rank and filter on
     * evidence rather than guess which entries are real.
     */
    public List<Prediction> predict(RatingMatrix matrix, Long userId, Collection<CandidateEvent> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        if (userId == null) {
            // No identity to personalise for — everyone gets the same ranking.
            List<Prediction> anonymous = new ArrayList<>(candidates.size());
            for (CandidateEvent candidate : candidates) {
                if (candidate != null && candidate.eventId() != null) {
                    anonymous.add(popularityPrediction(matrix, candidate));
                }
            }
            return anonymous;
        }

        List<Neighbour> neighbourhood = neighbourhoodOf(matrix, userId);
        double userMean = matrix.meanOf(userId);
        boolean hasHistory = !matrix.ratingsOf(userId).isEmpty();

        List<Prediction> predictions = new ArrayList<>(candidates.size());
        for (CandidateEvent candidate : candidates) {
            if (candidate == null || candidate.eventId() == null) {
                continue;
            }
            predictions.add(predictOne(matrix, userId, userMean, hasHistory, neighbourhood, candidate));
        }
        return predictions;
    }

    private Prediction predictOne(RatingMatrix matrix,
                                  Long userId,
                                  double userMean,
                                  boolean hasHistory,
                                  List<Neighbour> neighbourhood,
                                  CandidateEvent candidate) {

        long eventId = candidate.eventId();

        Optional<Estimate> userBased = neighbourhood.isEmpty()
                ? Optional.empty()
                : userBasedEstimate(matrix, eventId, neighbourhood);

        Optional<Estimate> itemBased = hasHistory
                ? itemBasedEstimate(matrix, userId, eventId)
                : Optional.empty();

        if (userBased.isPresent() && itemBased.isPresent()) {
            Estimate ub = userBased.get();
            Estimate ib = itemBased.get();
            double weight = Math.max(0.0, Math.min(1.0, properties.getUserBasedWeight()));
            double deviation = weight * ub.deviation() + (1 - weight) * ib.deviation();
            double confidence = weight * confidenceOf(ub.similarityMass())
                    + (1 - weight) * confidenceOf(ib.similarityMass());
            return new Prediction(eventId, clamp(userMean + deviation), confidence,
                    RecommendationStrategy.HYBRID_CF,
                    ub.support() + ib.support(), ib.topContributor());
        }

        if (userBased.isPresent()) {
            Estimate ub = userBased.get();
            return new Prediction(eventId, clamp(userMean + ub.deviation()),
                    confidenceOf(ub.similarityMass()),
                    RecommendationStrategy.USER_BASED_CF, ub.support(), null);
        }

        if (itemBased.isPresent()) {
            Estimate ib = itemBased.get();
            return new Prediction(eventId, clamp(userMean + ib.deviation()),
                    confidenceOf(ib.similarityMass()),
                    RecommendationStrategy.ITEM_BASED_CF, ib.support(), ib.topContributor());
        }

        // Nobody has rated this event, so there is nothing to correlate against.
        // Carry the neighbourhood's taste across via the event's metadata.
        if (!neighbourhood.isEmpty()) {
            Long categoryId = candidate.categoryId();
            if (categoryId != null) {
                Optional<Estimate> affinity = affinityEstimate(matrix, neighbourhood,
                        ratedId -> Objects.equals(categoryId, matrix.categoryOf(ratedId)));
                if (affinity.isPresent()) {
                    return bridged(eventId, userMean, affinity.get(), RecommendationStrategy.CATEGORY_AFFINITY);
                }
            }

            Long organizerId = candidate.organizerId();
            if (organizerId != null) {
                Optional<Estimate> affinity = affinityEstimate(matrix, neighbourhood,
                        ratedId -> Objects.equals(organizerId, matrix.organizerOf(ratedId)));
                if (affinity.isPresent()) {
                    return bridged(eventId, userMean, affinity.get(), RecommendationStrategy.ORGANIZER_AFFINITY);
                }
            }
        }

        return popularityPrediction(matrix, candidate);
    }

    private Prediction bridged(long eventId, double userMean, Estimate estimate, RecommendationStrategy strategy) {
        double confidence = confidenceOf(estimate.similarityMass()) * properties.getAffinityConfidencePenalty();
        return new Prediction(eventId, clamp(userMean + estimate.deviation()), confidence,
                strategy, estimate.support(), null);
    }

    // =========================================================================
    // Neighbourhoods
    // =========================================================================

    /**
     * The target's top-K most similar attendees.
     *
     * <p>Only attendees who share at least one rated event are considered:
     * anyone with no overlap has an undefined Pearson correlation anyway, so
     * scanning the rest of the user base would be pure waste.
     */
    public List<Neighbour> neighbourhoodOf(RatingMatrix matrix, Long userId) {
        if (userId == null) {
            return List.of();
        }
        Map<Long, Double> own = matrix.ratingsOf(userId);
        if (own.isEmpty()) {
            return List.of();
        }

        Set<Long> peers = new HashSet<>();
        for (Long ratedEventId : own.keySet()) {
            peers.addAll(matrix.ratersOf(ratedEventId).keySet());
        }
        peers.remove(userId);

        List<Neighbour> neighbours = new ArrayList<>();
        for (Long peer : peers) {
            double similarity = userSimilarity(matrix, userId, peer);
            if (similarity > properties.getMinSimilarity()) {
                neighbours.add(new Neighbour(peer, similarity));
            }
        }

        neighbours.sort(Comparator.comparingDouble(Neighbour::similarity).reversed());
        int limit = Math.min(neighbours.size(), Math.max(1, properties.getNeighbourhoodSize()));
        return List.copyOf(neighbours.subList(0, limit));
    }

    /**
     * Events most like the given one — "attendees who enjoyed this also enjoyed".
     *
     * <p>Requires the anchor event to have been rated; an unrated event has no
     * co-rating pattern to compare, and the result is legitimately empty.
     */
    public List<ScoredItem> mostSimilarEvents(RatingMatrix matrix, Long eventId, int limit) {
        if (eventId == null || !matrix.hasRatings(eventId) || limit <= 0) {
            return List.of();
        }

        Set<Long> reachable = new HashSet<>();
        for (Long raterId : matrix.ratersOf(eventId).keySet()) {
            reachable.addAll(matrix.ratingsOf(raterId).keySet());
        }
        reachable.remove(eventId);

        List<ScoredItem> similar = new ArrayList<>();
        for (Long other : reachable) {
            double similarity = itemSimilarity(matrix, eventId, other);
            if (similarity > properties.getMinSimilarity()) {
                similar.add(new ScoredItem(other, similarity));
            }
        }

        similar.sort(Comparator.comparingDouble(ScoredItem::similarity).reversed());
        return List.copyOf(similar.subList(0, Math.min(similar.size(), limit)));
    }

    // =========================================================================
    // Similarity
    // =========================================================================

    /** Pearson correlation over co-rated events, damped by overlap size. Range [-1, 1]. */
    public double userSimilarity(RatingMatrix matrix, Long userA, Long userB) {
        if (userA == null || userB == null) {
            return 0.0;
        }
        if (userA.equals(userB)) {
            return 1.0;
        }

        Map<Long, Double> ratingsA = matrix.ratingsOf(userA);
        Map<Long, Double> ratingsB = matrix.ratingsOf(userB);
        // Iterating the shorter side keeps this linear in the smaller history.
        Map<Long, Double> shorter = ratingsA.size() <= ratingsB.size() ? ratingsA : ratingsB;

        double meanA = matrix.meanOf(userA);
        double meanB = matrix.meanOf(userB);

        double covariance = 0.0;
        double varianceA = 0.0;
        double varianceB = 0.0;
        int overlap = 0;

        for (Long eventId : shorter.keySet()) {
            Double scoreA = ratingsA.get(eventId);
            Double scoreB = ratingsB.get(eventId);
            if (scoreA == null || scoreB == null) {
                continue;
            }
            double deviationA = scoreA - meanA;
            double deviationB = scoreB - meanB;
            covariance += deviationA * deviationB;
            varianceA += deviationA * deviationA;
            varianceB += deviationB * deviationB;
            overlap++;
        }

        if (overlap < properties.getMinCoRatedItems()) {
            return 0.0;
        }

        double denominator = Math.sqrt(varianceA) * Math.sqrt(varianceB);
        // A user who gave every event the same score has no deviations to
        // correlate — undefined, not "perfectly similar to everyone".
        if (denominator <= EPSILON) {
            return 0.0;
        }

        return clampSimilarity(covariance / denominator) * significanceWeight(overlap);
    }

    /** Adjusted cosine between two events over their common raters. Range [-1, 1]. */
    public double itemSimilarity(RatingMatrix matrix, Long eventA, Long eventB) {
        if (eventA == null || eventB == null) {
            return 0.0;
        }
        if (eventA.equals(eventB)) {
            return 1.0;
        }

        Map<Long, Double> ratersA = matrix.ratersOf(eventA);
        Map<Long, Double> ratersB = matrix.ratersOf(eventB);
        Map<Long, Double> shorter = ratersA.size() <= ratersB.size() ? ratersA : ratersB;

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        int overlap = 0;

        for (Long userId : shorter.keySet()) {
            Double scoreA = ratersA.get(userId);
            Double scoreB = ratersB.get(userId);
            if (scoreA == null || scoreB == null) {
                continue;
            }
            // Both terms centre on the same user's mean — that is the
            // "adjusted" part, and it is what strips out rater generosity.
            double userMean = matrix.meanOf(userId);
            double deviationA = scoreA - userMean;
            double deviationB = scoreB - userMean;
            dotProduct += deviationA * deviationB;
            normA += deviationA * deviationA;
            normB += deviationB * deviationB;
            overlap++;
        }

        if (overlap < properties.getMinCoRatedItems()) {
            return 0.0;
        }

        double denominator = Math.sqrt(normA) * Math.sqrt(normB);
        if (denominator <= EPSILON) {
            return 0.0;
        }

        return clampSimilarity(dotProduct / denominator) * significanceWeight(overlap);
    }

    // =========================================================================
    // Estimates
    // =========================================================================

    private Optional<Estimate> userBasedEstimate(RatingMatrix matrix, long eventId, List<Neighbour> neighbourhood) {
        double weightedDeviation = 0.0;
        double similarityMass = 0.0;
        int support = 0;

        for (Neighbour neighbour : neighbourhood) {
            Double score = matrix.ratingsOf(neighbour.userId()).get(eventId);
            if (score == null) {
                continue;
            }
            double similarity = neighbour.similarity();
            weightedDeviation += similarity * (score - matrix.meanOf(neighbour.userId()));
            similarityMass += Math.abs(similarity);
            support++;
        }

        if (support == 0 || similarityMass <= EPSILON) {
            return Optional.empty();
        }
        return Optional.of(new Estimate(weightedDeviation / similarityMass, similarityMass, support, null));
    }

    private Optional<Estimate> itemBasedEstimate(RatingMatrix matrix, Long userId, long eventId) {
        if (!matrix.hasRatings(eventId)) {
            return Optional.empty();
        }

        Map<Long, Double> own = matrix.ratingsOf(userId);
        List<ScoredItem> similarRated = new ArrayList<>();
        for (Long ratedEventId : own.keySet()) {
            if (ratedEventId == null || ratedEventId == eventId) {
                continue;
            }
            double similarity = itemSimilarity(matrix, eventId, ratedEventId);
            if (similarity > properties.getMinSimilarity()) {
                similarRated.add(new ScoredItem(ratedEventId, similarity));
            }
        }
        if (similarRated.isEmpty()) {
            return Optional.empty();
        }

        similarRated.sort(Comparator.comparingDouble(ScoredItem::similarity).reversed());
        List<ScoredItem> top = similarRated.subList(0,
                Math.min(similarRated.size(), Math.max(1, properties.getItemNeighbourhoodSize())));

        double userMean = matrix.meanOf(userId);
        double weightedDeviation = 0.0;
        double similarityMass = 0.0;
        for (ScoredItem item : top) {
            double score = own.get(item.eventId());
            weightedDeviation += item.similarity() * (score - userMean);
            similarityMass += Math.abs(item.similarity());
        }

        if (similarityMass <= EPSILON) {
            return Optional.empty();
        }
        return Optional.of(new Estimate(weightedDeviation / similarityMass, similarityMass,
                top.size(), top.getFirst().eventId()));
    }

    /**
     * How the neighbourhood felt about other events matching {@code matches}
     * — the bridge that gets a score onto an event nobody has rated.
     *
     * <p>Every qualifying rating contributes its rater's similarity, so a
     * neighbour who rated six events in the category weighs more than one who
     * rated a single event there.
     */
    private Optional<Estimate> affinityEstimate(RatingMatrix matrix,
                                                List<Neighbour> neighbourhood,
                                                LongPredicate matches) {
        double weightedDeviation = 0.0;
        double similarityMass = 0.0;
        int support = 0;

        for (Neighbour neighbour : neighbourhood) {
            double neighbourMean = matrix.meanOf(neighbour.userId());
            for (Map.Entry<Long, Double> rating : matrix.ratingsOf(neighbour.userId()).entrySet()) {
                if (!matches.test(rating.getKey())) {
                    continue;
                }
                double similarity = neighbour.similarity();
                weightedDeviation += similarity * (rating.getValue() - neighbourMean);
                similarityMass += Math.abs(similarity);
                support++;
            }
        }

        if (support == 0 || similarityMass <= EPSILON) {
            return Optional.empty();
        }
        return Optional.of(new Estimate(weightedDeviation / similarityMass, similarityMass, support, null));
    }

    /**
     * Personalisation-free ranking for attendees the engine knows nothing about.
     *
     * <p>Uses the Bayesian weighted rating so that thin evidence cannot win:
     * an event with one 5-star review scores barely above the global mean,
     * while one with forty 4.5s ranks near its true average.
     */
    private Prediction popularityPrediction(RatingMatrix matrix, CandidateEvent candidate) {
        long eventId = candidate.eventId();
        double globalMean = matrix.globalMean();
        double minimumVotes = Math.max(EPSILON, properties.getBayesianMinimumVotes());

        Map<Long, Double> raters = matrix.ratersOf(eventId);
        if (!raters.isEmpty()) {
            double votes = raters.size();
            double average = raters.values().stream().mapToDouble(Double::doubleValue).average().orElse(globalMean);
            return new Prediction(eventId,
                    clamp(bayesianWeightedRating(average, votes, globalMean, minimumVotes)),
                    popularityConfidence(votes, minimumVotes),
                    RecommendationStrategy.GLOBAL_POPULARITY, (int) votes, null);
        }

        double[] totals = matrix.categoryTotals(candidate.categoryId());
        if (totals != null && totals[1] > 0) {
            double votes = totals[1];
            double average = totals[0] / votes;
            return new Prediction(eventId,
                    clamp(bayesianWeightedRating(average, votes, globalMean, minimumVotes)),
                    popularityConfidence(votes, minimumVotes) * properties.getAffinityConfidencePenalty(),
                    RecommendationStrategy.CATEGORY_POPULARITY, (int) votes, null);
        }

        // Nothing at all is known — the neutral answer, honestly marked as such.
        return new Prediction(eventId, clamp(globalMean), 0.0,
                RecommendationStrategy.GLOBAL_POPULARITY, 0, null);
    }

    private double bayesianWeightedRating(double average, double votes, double globalMean, double minimumVotes) {
        return (votes / (votes + minimumVotes)) * average
                + (minimumVotes / (votes + minimumVotes)) * globalMean;
    }

    // =========================================================================
    // Scaling helpers
    // =========================================================================

    /**
     * Turns accumulated similarity into a 0..1 confidence.
     *
     * <p>Saturating rather than linear: the first few strong neighbours move it
     * a lot, the thirtieth barely at all, and it can never reach 1 — no
     * neighbourhood prediction deserves certainty.
     */
    private double confidenceOf(double similarityMass) {
        double shrinkage = Math.max(EPSILON, properties.getConfidenceShrinkage());
        return similarityMass / (similarityMass + shrinkage);
    }

    private double popularityConfidence(double votes, double minimumVotes) {
        return properties.getPopularityConfidenceCap() * (votes / (votes + minimumVotes));
    }

    private double significanceWeight(int overlap) {
        int threshold = Math.max(1, properties.getSignificanceThreshold());
        return Math.min(overlap, threshold) / (double) threshold;
    }

    /** Guards against floating-point drift pushing a correlation just outside [-1, 1]. */
    private double clampSimilarity(double similarity) {
        if (Double.isNaN(similarity) || Double.isInfinite(similarity)) {
            return 0.0;
        }
        return Math.max(-1.0, Math.min(1.0, similarity));
    }

    private double clamp(double score) {
        if (Double.isNaN(score)) {
            return properties.getMinScore();
        }
        return Math.max(properties.getMinScore(), Math.min(properties.getMaxScore(), score));
    }

    /**
     * An unresolved prediction: a deviation from the target's mean, plus the
     * evidence behind it. Kept separate from {@link Prediction} so the two
     * models can be blended before anything is committed to a final score.
     */
    private record Estimate(double deviation, double similarityMass, int support, Long topContributor) {
    }
}
