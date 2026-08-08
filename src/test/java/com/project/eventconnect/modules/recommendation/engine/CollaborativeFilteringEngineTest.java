package com.project.eventconnect.modules.recommendation.engine;

import com.project.eventconnect.modules.rating.dto.projection.RatingSignal;
import com.project.eventconnect.modules.recommendation.config.RecommendationProperties;
import com.project.eventconnect.modules.recommendation.enums.RecommendationStrategy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Exercises the mathematics directly — no Spring context, no database.
 *
 * <p>The fixture is deliberately tiny and hand-checkable: three attendees whose
 * tastes are constructed to be identical, opposed, or absent, so every expected
 * value below can be derived on paper rather than recorded from a previous run.
 */
class CollaborativeFilteringEngineTest {

    // Category 100
    private static final long EVENT_A = 10L;
    private static final long EVENT_B = 11L;
    private static final long EVENT_C = 12L;
    // Category 200
    private static final long EVENT_D = 20L;
    // Never rated — stands in for an upcoming event
    private static final long UPCOMING = 99L;

    private static final long CATEGORY_MUSIC = 100L;
    private static final long CATEGORY_TECH = 200L;
    private static final long ORGANIZER = 500L;

    private static final long ALICE = 1L;
    private static final long BOB = 2L;      // rates exactly like Alice
    private static final long CARLA = 3L;    // rates the opposite way
    private static final long NEWCOMER = 404L;

    private RecommendationProperties defaults() {
        return new RecommendationProperties();
    }

    private CollaborativeFilteringEngine engine(RecommendationProperties properties) {
        return new CollaborativeFilteringEngine(properties);
    }

    private CollaborativeFilteringEngine engine() {
        return engine(defaults());
    }

    /**
     * Alice and Bob agree; Carla is their mirror image. Bob and Carla have both
     * also rated EVENT_D, which Alice has not — so it is a legitimate candidate
     * for her.
     */
    private RatingMatrix fixture() {
        List<RatingSignal> signals = new ArrayList<>();
        signals.add(signal(ALICE, EVENT_A, 5, CATEGORY_MUSIC));
        signals.add(signal(ALICE, EVENT_B, 4, CATEGORY_MUSIC));
        signals.add(signal(ALICE, EVENT_C, 2, CATEGORY_MUSIC));

        signals.add(signal(BOB, EVENT_A, 5, CATEGORY_MUSIC));
        signals.add(signal(BOB, EVENT_B, 4, CATEGORY_MUSIC));
        signals.add(signal(BOB, EVENT_C, 2, CATEGORY_MUSIC));
        signals.add(signal(BOB, EVENT_D, 5, CATEGORY_TECH));

        signals.add(signal(CARLA, EVENT_A, 1, CATEGORY_MUSIC));
        signals.add(signal(CARLA, EVENT_B, 2, CATEGORY_MUSIC));
        signals.add(signal(CARLA, EVENT_C, 5, CATEGORY_MUSIC));
        signals.add(signal(CARLA, EVENT_D, 1, CATEGORY_TECH));

        return RatingMatrix.build(signals);
    }

    private RatingSignal signal(long userId, long eventId, int score, long categoryId) {
        return new RatingSignal(userId, eventId, score, categoryId, ORGANIZER);
    }

    private Map<Long, Prediction> byEvent(List<Prediction> predictions) {
        return predictions.stream()
                .collect(Collectors.toMap(Prediction::eventId, Function.identity()));
    }

    // =====================================================================
    @Nested
    @DisplayName("user similarity (Pearson)")
    class UserSimilarity {

        @Test
        @DisplayName("identical rating patterns correlate perfectly, then get damped by overlap size")
        void identicalTastesCorrelate() {
            // Both attendees rated the same three events with the same scores,
            // so their deviation vectors are identical and the raw correlation
            // is exactly 1.0. Significance weighting then scales it by
            // 3 co-rated events against a threshold of 8 — a flat 0.375.
            RatingMatrix matrix = RatingMatrix.build(List.of(
                    signal(ALICE, EVENT_A, 5, CATEGORY_MUSIC),
                    signal(ALICE, EVENT_B, 4, CATEGORY_MUSIC),
                    signal(ALICE, EVENT_C, 2, CATEGORY_MUSIC),
                    signal(BOB, EVENT_A, 5, CATEGORY_MUSIC),
                    signal(BOB, EVENT_B, 4, CATEGORY_MUSIC),
                    signal(BOB, EVENT_C, 2, CATEGORY_MUSIC)
            ));
            assertThat(engine().userSimilarity(matrix, ALICE, BOB)).isCloseTo(0.375, within(1e-9));
        }

        @Test
        @DisplayName("opposed rating patterns correlate negatively")
        void opposedTastesCorrelateNegatively() {
            assertThat(engine().userSimilarity(fixture(), ALICE, CARLA)).isNegative();
        }

        @Test
        @DisplayName("agreement outranks disagreement even when rated sets differ in size")
        void agreementOutranksDisagreement() {
            // In the shared fixture Bob has a fourth rating Alice lacks, which
            // shifts his mean and stops the correlation being a clean 1.0. The
            // ordering against Carla must hold regardless.
            RatingMatrix matrix = fixture();
            assertThat(engine().userSimilarity(matrix, ALICE, BOB))
                    .isPositive()
                    .isGreaterThan(engine().userSimilarity(matrix, ALICE, CARLA));
        }

        @Test
        @DisplayName("a harsh rater and a generous one are recognised as agreeing")
        void meanCentringNormalisesRaterGenerosity() {
            // Same shape, different absolute levels: 5/4/3 against 3/2/1. Only
            // deviations are compared, so this must read as perfect agreement.
            RatingMatrix matrix = RatingMatrix.build(List.of(
                    signal(ALICE, EVENT_A, 5, CATEGORY_MUSIC),
                    signal(ALICE, EVENT_B, 4, CATEGORY_MUSIC),
                    signal(ALICE, EVENT_C, 3, CATEGORY_MUSIC),
                    signal(BOB, EVENT_A, 3, CATEGORY_MUSIC),
                    signal(BOB, EVENT_B, 2, CATEGORY_MUSIC),
                    signal(BOB, EVENT_C, 1, CATEGORY_MUSIC)
            ));
            assertThat(engine().userSimilarity(matrix, ALICE, BOB)).isCloseTo(0.375, within(1e-9));
        }

        @Test
        @DisplayName("a user who scores everything the same carries no signal")
        void zeroVarianceYieldsZeroSimilarity() {
            RatingMatrix matrix = RatingMatrix.build(List.of(
                    signal(ALICE, EVENT_A, 4, CATEGORY_MUSIC),
                    signal(ALICE, EVENT_B, 4, CATEGORY_MUSIC),
                    signal(ALICE, EVENT_C, 4, CATEGORY_MUSIC),
                    signal(BOB, EVENT_A, 5, CATEGORY_MUSIC),
                    signal(BOB, EVENT_B, 4, CATEGORY_MUSIC),
                    signal(BOB, EVENT_C, 3, CATEGORY_MUSIC)
            ));
            assertThat(engine().userSimilarity(matrix, ALICE, BOB)).isZero();
        }

        @Test
        @DisplayName("a single co-rated event is not enough to claim similarity")
        void tooLittleOverlapYieldsZero() {
            RatingMatrix matrix = RatingMatrix.build(List.of(
                    signal(ALICE, EVENT_A, 5, CATEGORY_MUSIC),
                    signal(ALICE, EVENT_B, 2, CATEGORY_MUSIC),
                    signal(BOB, EVENT_A, 5, CATEGORY_MUSIC),
                    signal(BOB, EVENT_C, 3, CATEGORY_MUSIC)
            ));
            assertThat(engine().userSimilarity(matrix, ALICE, BOB)).isZero();
        }

        @Test
        @DisplayName("significance weighting: broader agreement outranks a lucky coincidence")
        void widerOverlapOutweighsNarrowOverlap() {
            // Both pairs correlate perfectly; only the amount of evidence differs.
            List<RatingSignal> narrow = new ArrayList<>(List.of(
                    signal(ALICE, 1L, 5, CATEGORY_MUSIC),
                    signal(ALICE, 2L, 1, CATEGORY_MUSIC),
                    signal(BOB, 1L, 5, CATEGORY_MUSIC),
                    signal(BOB, 2L, 1, CATEGORY_MUSIC)
            ));
            List<RatingSignal> wide = new ArrayList<>();
            for (int i = 1; i <= 8; i++) {
                int score = i % 2 == 0 ? 5 : 1;
                wide.add(signal(ALICE, i, score, CATEGORY_MUSIC));
                wide.add(signal(BOB, i, score, CATEGORY_MUSIC));
            }

            double narrowSimilarity = engine().userSimilarity(RatingMatrix.build(narrow), ALICE, BOB);
            double wideSimilarity = engine().userSimilarity(RatingMatrix.build(wide), ALICE, BOB);

            assertThat(narrowSimilarity).isCloseTo(0.25, within(1e-9));   // 2/8 of a perfect 1.0
            assertThat(wideSimilarity).isCloseTo(1.0, within(1e-9));      // 8/8
            assertThat(wideSimilarity).isGreaterThan(narrowSimilarity);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("item similarity (adjusted cosine)")
    class ItemSimilarity {

        @Test
        @DisplayName("events that co-raters treated alike are similar")
        void coRatedEventsAreSimilar() {
            // Bob and Carla both rated EVENT_D and EVENT_A the same way relative
            // to their own means, so the two events move together.
            assertThat(engine().itemSimilarity(fixture(), EVENT_D, EVENT_A)).isPositive();
        }

        @Test
        @DisplayName("events that co-raters split over are dissimilar")
        void oppositelyRatedEventsAreDissimilar() {
            assertThat(engine().itemSimilarity(fixture(), EVENT_D, EVENT_C)).isNegative();
        }

        @Test
        @DisplayName("an unrated event is similar to nothing")
        void unratedEventHasNoNeighbours() {
            assertThat(engine().itemSimilarity(fixture(), UPCOMING, EVENT_A)).isZero();
            assertThat(engine().mostSimilarEvents(fixture(), UPCOMING, 5)).isEmpty();
        }

        @Test
        @DisplayName("neighbours come back strongest first, with negatives dropped")
        void neighboursAreRankedAndFiltered() {
            List<ScoredItem> similar = engine().mostSimilarEvents(fixture(), EVENT_D, 5);

            assertThat(similar).isNotEmpty();
            assertThat(similar.getFirst().eventId()).isEqualTo(EVENT_A);
            assertThat(similar).noneMatch(item -> item.eventId() == EVENT_C);
            assertThat(similar).isSortedAccordingTo(
                    (left, right) -> Double.compare(right.similarity(), left.similarity()));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("prediction")
    class Predict {

        @Test
        @DisplayName("blends both models when the candidate has ratings and the user has history")
        void hybridPredictionForWarmCandidate() {
            // Alice's mean is 11/3 ≈ 3.67. Bob — her only positive neighbour —
            // rated EVENT_D a full point above his own mean, and EVENT_D also
            // resembles events Alice scored highly. Both signals push up.
            Prediction prediction = byEvent(engine().predict(
                    fixture(), ALICE, List.of(new CandidateEvent(EVENT_D, CATEGORY_TECH, ORGANIZER))))
                    .get(EVENT_D);

            assertThat(prediction.strategy()).isEqualTo(RecommendationStrategy.HYBRID_CF);
            assertThat(prediction.score()).isGreaterThan(4.0);
            assertThat(prediction.confidence()).isBetween(0.0, 1.0);
            assertThat(prediction.support()).isPositive();
        }

        @Test
        @DisplayName("falls back to category affinity for an event nobody has rated")
        void coldCandidateUsesNeighbourhoodCategoryAffinity() {
            Prediction prediction = byEvent(engine().predict(
                    fixture(), ALICE, List.of(new CandidateEvent(UPCOMING, CATEGORY_MUSIC, ORGANIZER))))
                    .get(UPCOMING);

            assertThat(prediction.strategy()).isEqualTo(RecommendationStrategy.CATEGORY_AFFINITY);
            assertThat(prediction.score()).isBetween(1.0, 5.0);
            // Bridged scores must not masquerade as direct predictions.
            assertThat(prediction.confidence()).isLessThan(1.0);
        }

        @Test
        @DisplayName("an attendee with no ratings gets the event's Bayesian average")
        void coldUserFallsBackToPopularity() {
            Prediction prediction = byEvent(engine().predict(
                    fixture(), NEWCOMER, List.of(new CandidateEvent(EVENT_D, CATEGORY_TECH, ORGANIZER))))
                    .get(EVENT_D);

            // EVENT_D averages 3.0 across 2 votes; the global mean is 36/11 ≈ 3.27.
            // With m = 5 the weighted rating lands between the two, nearer the mean.
            assertThat(prediction.strategy()).isEqualTo(RecommendationStrategy.GLOBAL_POPULARITY);
            assertThat(prediction.score()).isCloseTo(3.19, within(0.02));
            assertThat(prediction.confidence()).isLessThanOrEqualTo(0.25);
        }

        @Test
        @DisplayName("an unknown attendee and an unrated event fall back to category popularity")
        void coldUserAndColdCandidateUseCategoryPopularity() {
            Prediction prediction = byEvent(engine().predict(
                    fixture(), NEWCOMER, List.of(new CandidateEvent(UPCOMING, CATEGORY_MUSIC, ORGANIZER))))
                    .get(UPCOMING);

            assertThat(prediction.strategy()).isEqualTo(RecommendationStrategy.CATEGORY_POPULARITY);
            assertThat(prediction.score()).isBetween(1.0, 5.0);
        }

        @Test
        @DisplayName("ten consistent ratings outrank a single five-star review")
        void bayesianDampingProtectsAgainstThinEvidence() {
            List<RatingSignal> signals = new ArrayList<>();
            // A broad base of weak scores puts the global mean near 3 — the
            // level a thinly-rated event gets pulled back toward.
            for (int i = 0; i < 10; i++) {
                signals.add(new RatingSignal(3000L + i, EVENT_C, 2, CATEGORY_MUSIC, ORGANIZER));
            }
            // One enthusiastic review.
            signals.add(signal(ALICE, EVENT_A, 5, CATEGORY_MUSIC));
            // Ten consistent fours from ten different attendees.
            for (int i = 0; i < 10; i++) {
                signals.add(new RatingSignal(1000L + i, EVENT_B, 4, CATEGORY_MUSIC, ORGANIZER));
            }
            RatingMatrix matrix = RatingMatrix.build(signals);

            Map<Long, Prediction> predictions = byEvent(engine().predict(matrix, NEWCOMER, List.of(
                    new CandidateEvent(EVENT_A, CATEGORY_MUSIC, ORGANIZER),
                    new CandidateEvent(EVENT_B, CATEGORY_MUSIC, ORGANIZER))));

            double thinlyRated = predictions.get(EVENT_A).score();
            double wellRated = predictions.get(EVENT_B).score();

            // A raw average of 5.0 backed by one vote is dragged most of the way
            // back to the global mean; an average of 4.0 backed by ten holds.
            assertThat(thinlyRated).isLessThan(4.0);
            assertThat(wellRated).isGreaterThan(thinlyRated);
            // Confidence tracks the evidence too, not just the score.
            assertThat(predictions.get(EVENT_B).confidence())
                    .isGreaterThan(predictions.get(EVENT_A).confidence());
        }

        @Test
        @DisplayName("every score stays on the 1..5 scale and every candidate is answered")
        void predictionsAreBoundedAndComplete() {
            List<CandidateEvent> candidates = List.of(
                    new CandidateEvent(EVENT_D, CATEGORY_TECH, ORGANIZER),
                    new CandidateEvent(UPCOMING, CATEGORY_MUSIC, ORGANIZER),
                    new CandidateEvent(777L, null, null));

            List<Prediction> predictions = engine().predict(fixture(), ALICE, candidates);

            assertThat(predictions).hasSize(3);
            assertThat(predictions).allSatisfy(prediction -> {
                assertThat(prediction.score()).isBetween(1.0, 5.0);
                assertThat(prediction.confidence()).isBetween(0.0, 1.0);
                assertThat(prediction.strategy()).isNotNull();
            });
        }

        @Test
        @DisplayName("an empty matrix degrades to the neutral score rather than failing")
        void emptyMatrixIsSurvivable() {
            RatingMatrix empty = RatingMatrix.build(List.of());

            List<Prediction> predictions = engine().predict(empty, ALICE,
                    List.of(new CandidateEvent(UPCOMING, CATEGORY_MUSIC, ORGANIZER)));

            assertThat(empty.isEmpty()).isTrue();
            assertThat(predictions).hasSize(1);
            assertThat(predictions.getFirst().strategy())
                    .isEqualTo(RecommendationStrategy.GLOBAL_POPULARITY);
            assertThat(predictions.getFirst().score()).isCloseTo(3.0, within(1e-9));
            assertThat(predictions.getFirst().confidence()).isZero();
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("neighbourhood selection")
    class Neighbourhood {

        @Test
        @DisplayName("keeps positively correlated peers and drops the rest")
        void onlyPositiveNeighboursSurvive() {
            List<Neighbour> neighbours = engine().neighbourhoodOf(fixture(), ALICE);

            assertThat(neighbours).extracting(Neighbour::userId).containsExactly(BOB);
            assertThat(neighbours).noneMatch(neighbour -> neighbour.userId() == CARLA);
        }

        @Test
        @DisplayName("an attendee with no ratings has no neighbourhood")
        void coldUserHasNoNeighbourhood() {
            assertThat(engine().neighbourhoodOf(fixture(), NEWCOMER)).isEmpty();
        }

        @Test
        @DisplayName("respects the configured top-K bound")
        void neighbourhoodIsCapped() {
            RecommendationProperties properties = defaults();
            properties.setNeighbourhoodSize(1);
            properties.setSignificanceThreshold(2);

            List<RatingSignal> signals = new ArrayList<>();
            signals.add(signal(ALICE, EVENT_A, 5, CATEGORY_MUSIC));
            signals.add(signal(ALICE, EVENT_B, 1, CATEGORY_MUSIC));
            for (int i = 0; i < 5; i++) {
                signals.add(new RatingSignal(2000L + i, EVENT_A, 5, CATEGORY_MUSIC, ORGANIZER));
                signals.add(new RatingSignal(2000L + i, EVENT_B, 1, CATEGORY_MUSIC, ORGANIZER));
            }

            List<Neighbour> neighbours = engine(properties)
                    .neighbourhoodOf(RatingMatrix.build(signals), ALICE);

            assertThat(neighbours).hasSize(1);
        }
    }
}
