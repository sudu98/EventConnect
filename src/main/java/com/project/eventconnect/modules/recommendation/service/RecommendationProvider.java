package com.project.eventconnect.modules.recommendation.service;

import com.project.eventconnect.config.cache_config.CacheConfig;
import com.project.eventconnect.modules.booking.enums.BookingStatus;
import com.project.eventconnect.modules.booking.repository.BookingRepository;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.event.enums.EventStatus;
import com.project.eventconnect.modules.event.exception.EventNotFoundException;
import com.project.eventconnect.modules.event.mapper.EventMapper;
import com.project.eventconnect.modules.event.repository.EventRepository;
import com.project.eventconnect.modules.rating.repository.EventRatingRepository;
import com.project.eventconnect.modules.recommendation.config.RecommendationProperties;
import com.project.eventconnect.modules.recommendation.dto.response.RecommendedEventResponse;
import com.project.eventconnect.modules.recommendation.dto.response.SimilarEventResponse;
import com.project.eventconnect.modules.recommendation.engine.CandidateEvent;
import com.project.eventconnect.modules.recommendation.engine.CollaborativeFilteringEngine;
import com.project.eventconnect.modules.recommendation.engine.Prediction;
import com.project.eventconnect.modules.recommendation.engine.RatingMatrix;
import com.project.eventconnect.modules.recommendation.engine.ScoredItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds the rating matrix, runs the engine and dresses the result up for the API.
 *
 * <p>Deliberately a separate bean from {@link RecommendationServiceImpl} rather
 * than a private method on it: Spring's cache advice lives on a proxy, and a
 * method calling a {@code @Cacheable} sibling on {@code this} would bypass it
 * entirely. Crossing a bean boundary is what makes these caches real.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class RecommendationProvider {

    /**
     * Padding for the {@code NOT IN} clause — JPQL cannot render an empty list,
     * and no event will ever carry this id.
     */
    private static final Long NO_SUCH_EVENT = -1L;

    /** A booking in any of these states means the attendee already has a seat. */
    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES = List.of(
            BookingStatus.REQUESTED,
            BookingStatus.PENDING_PAYMENT,
            BookingStatus.CONFIRMED
    );

    /** Never surface these as "similar" — one is unpublished, the other is off. */
    private static final Set<EventStatus> UNLISTABLE = EnumSet.of(EventStatus.DRAFT, EventStatus.CANCELLED);

    private final EventRatingRepository eventRatingRepository;
    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final CollaborativeFilteringEngine engine;
    private final EventMapper eventMapper;
    private final RecommendationProperties properties;

    /**
     * Top {@code limit} upcoming events for one attendee, best first.
     *
     * <p>Cached per (attendee, limit). Any rating write clears the whole cache —
     * a single new rating shifts similarities across the entire matrix, so
     * evicting one entry would leave everyone else reading a stale model.
     */
    @Cacheable(cacheNames = CacheConfig.RECOMMENDATION_BY_ATTENDEE_CACHE, key = "#attendeeId + '-' + #limit")
    @Transactional(readOnly = true)
    public List<RecommendedEventResponse> recommendFor(Long attendeeId, int limit) {
        RatingMatrix matrix = RatingMatrix.build(eventRatingRepository.findAllSignals());

        List<Event> candidates = loadCandidates(attendeeId);
        if (candidates.isEmpty()) {
            log.info("No candidate events to recommend. attendeeId={}", attendeeId);
            return List.of();
        }

        List<CandidateEvent> inputs = candidates.stream()
                .map(event -> new CandidateEvent(event.getId(), categoryIdOf(event), organizerIdOf(event)))
                .toList();

        List<Prediction> predictions = engine.predict(matrix, attendeeId, inputs);

        Map<Long, Event> eventsById = candidates.stream()
                .collect(Collectors.toMap(Event::getId, Function.identity(), (first, second) -> first));

        List<Prediction> ranked = predictions.stream()
                .sorted(ordering(eventsById))
                .limit(Math.max(1, limit))
                .toList();

        Map<Long, String> contributorTitles = loadContributorTitles(ranked);

        log.info("Recommended {} of {} candidate events. attendeeId={}, raters={}, ratedEvents={}",
                ranked.size(), candidates.size(), attendeeId, matrix.userCount(), matrix.eventCount());

        return ranked.stream()
                .map(prediction -> toResponse(prediction, eventsById.get(prediction.eventId()), contributorTitles))
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Events whose raters overlap with this one's — pure item-based CF.
     *
     * <p>Only events that have actually accumulated ratings can appear here, so
     * an anchor nobody has rated yet correctly yields an empty list rather than
     * a fabricated one.
     */
    @Cacheable(cacheNames = CacheConfig.SIMILAR_EVENTS_CACHE, key = "#eventId + '-' + #limit")
    @Transactional(readOnly = true)
    public List<SimilarEventResponse> similarTo(Long eventId, int limit) {
        Event anchor = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found with id: " + eventId));

        RatingMatrix matrix = RatingMatrix.build(eventRatingRepository.findAllSignals());

        // Over-fetch: some neighbours will be filtered out as unlistable below.
        int fetchSize = Math.max(1, limit) * 3;
        List<ScoredItem> similar = engine.mostSimilarEvents(matrix, eventId, fetchSize);
        if (similar.isEmpty()) {
            log.info("No item-item neighbours for eventId={} (ratings on it: {})",
                    eventId, matrix.ratersOf(eventId).size());
            return List.of();
        }

        Map<Long, Event> eventsById = eventRepository
                .findAllWithRelationsByIdIn(similar.stream().map(ScoredItem::eventId).toList())
                .stream()
                .collect(Collectors.toMap(Event::getId, Function.identity(), (first, second) -> first));

        String anchorTitle = anchor.getTitle();
        List<SimilarEventResponse> results = new ArrayList<>();
        for (ScoredItem item : similar) {
            Event event = eventsById.get(item.eventId());
            if (event == null || UNLISTABLE.contains(event.getStatus())) {
                continue;
            }
            results.add(SimilarEventResponse.builder()
                    .event(eventMapper.toResponseDto(event))
                    .similarity(round(item.similarity()))
                    .reason("Attendees who rated \"" + anchorTitle + "\" rated this one similarly")
                    .build());
            if (results.size() == Math.max(1, limit)) {
                break;
            }
        }
        return results;
    }

    // =========================================================================
    // Candidate selection
    // =========================================================================

    private List<Event> loadCandidates(Long attendeeId) {
        Set<Long> excluded = new LinkedHashSet<>();
        excluded.add(NO_SUCH_EVENT);
        excluded.addAll(eventRatingRepository.findRatedEventIdsByAttendeeId(attendeeId));
        excluded.addAll(bookingRepository.findEventIdsByAttendeeIdAndStatuses(attendeeId, ACTIVE_BOOKING_STATUSES));

        return eventRepository.findRecommendationCandidates(
                EventStatus.UPCOMING,
                LocalDateTime.now(),
                excluded,
                PageRequest.of(0, Math.max(1, properties.getMaxCandidates()))
        );
    }

    /**
     * Best score first, then best-evidenced, then soonest.
     *
     * <p>The confidence tie-break matters: predictions cluster tightly around
     * the user's mean, so without it a one-neighbour guess and a thirty-
     * neighbour consensus that landed on the same 4.2 would order arbitrarily.
     */
    private Comparator<Prediction> ordering(Map<Long, Event> eventsById) {
        return Comparator
                .<Prediction>comparingDouble(Prediction::score)
                .thenComparingDouble(Prediction::confidence)
                .reversed()
                .thenComparing(
                        prediction -> {
                            Event event = eventsById.get(prediction.eventId());
                            return event == null ? null : event.getStartDateTime();
                        },
                        Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private Map<Long, String> loadContributorTitles(List<Prediction> ranked) {
        Set<Long> ids = new HashSet<>();
        for (Prediction prediction : ranked) {
            if (prediction.topContributorEventId() != null) {
                ids.add(prediction.topContributorEventId());
            }
        }
        if (ids.isEmpty()) {
            return Map.of();
        }
        return eventRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Event::getId, Event::getTitle, (first, second) -> first));
    }

    // =========================================================================
    // Presentation
    // =========================================================================

    private RecommendedEventResponse toResponse(Prediction prediction,
                                                Event event,
                                                Map<Long, String> contributorTitles) {
        if (event == null) {
            return null;
        }
        return RecommendedEventResponse.builder()
                .event(eventMapper.toResponseDto(event))
                .predictedRating(round(prediction.score()))
                .confidence(round(prediction.confidence()))
                .strategy(prediction.strategy())
                .reason(reasonFor(prediction, event, contributorTitles))
                .build();
    }

    private String reasonFor(Prediction prediction, Event event, Map<Long, String> contributorTitles) {
        String categoryName = event.getCategory() != null ? event.getCategory().getName() : "this category";
        String organizerName = event.getOrganizer() != null ? event.getOrganizer().getBusinessName() : "this organizer";
        String anchorTitle = prediction.topContributorEventId() == null
                ? null
                : contributorTitles.get(prediction.topContributorEventId());

        return switch (prediction.strategy()) {
            case USER_BASED_CF -> "%d attendee(s) with taste like yours rated this around %s/5"
                    .formatted(prediction.support(), format(prediction.score()));
            case HYBRID_CF -> anchorTitle != null
                    ? "Matches your rating of \"%s\" and what similar attendees enjoyed".formatted(anchorTitle)
                    : "Matches both your rating history and attendees with similar taste";
            case ITEM_BASED_CF -> anchorTitle != null
                    ? "Because you rated \"%s\"".formatted(anchorTitle)
                    : "Similar to events you have rated highly";
            case CATEGORY_AFFINITY -> "Attendees with taste like yours rate %s events highly".formatted(categoryName);
            case ORGANIZER_AFFINITY -> "Attendees with taste like yours rate events by %s highly".formatted(organizerName);
            case CATEGORY_POPULARITY -> "Among the best rated in %s".formatted(categoryName);
            case GLOBAL_POPULARITY -> prediction.support() > 0
                    ? "Rated %s/5 by %d attendee(s)".formatted(format(prediction.score()), prediction.support())
                    : "New on EventConnect — not enough ratings to personalise yet";
        };
    }

    private Long categoryIdOf(Event event) {
        return event.getCategory() != null ? event.getCategory().getId() : null;
    }

    private Long organizerIdOf(Event event) {
        return event.getOrganizer() != null ? event.getOrganizer().getId() : null;
    }

    private String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private Double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
