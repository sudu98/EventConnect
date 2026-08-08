package com.project.eventconnect.modules.rating.service;

import com.project.eventconnect.config.cache_config.CacheConfig;
import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.booking.enums.BookingStatus;
import com.project.eventconnect.modules.booking.repository.BookingRepository;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.event.enums.EventStatus;
import com.project.eventconnect.modules.event.exception.EventNotFoundException;
import com.project.eventconnect.modules.event.repository.EventRepository;
import com.project.eventconnect.modules.rating.dto.projection.EventRatingStats;
import com.project.eventconnect.modules.rating.dto.request.EventRatingRequest;
import com.project.eventconnect.modules.rating.dto.request.EventRatingUpdateRequest;
import com.project.eventconnect.modules.rating.dto.response.EventRatingResponse;
import com.project.eventconnect.modules.rating.dto.response.EventRatingSummaryResponse;
import com.project.eventconnect.modules.rating.entity.EventRating;
import com.project.eventconnect.modules.rating.exception.DuplicateRatingException;
import com.project.eventconnect.modules.rating.exception.RatingNotAllowedException;
import com.project.eventconnect.modules.rating.exception.RatingNotFoundException;
import com.project.eventconnect.modules.rating.mapper.EventRatingMapper;
import com.project.eventconnect.modules.rating.repository.EventRatingRepository;
import com.project.eventconnect.shared.resource.PageModel;
import com.project.eventconnect.shared.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class EventRatingServiceImpl implements EventRatingService {

    /** An event in one of these states has no experience to rate. */
    private static final Set<EventStatus> UNRATABLE_STATUSES =
            EnumSet.of(EventStatus.DRAFT, EventStatus.CANCELLED, EventStatus.CLOSED);

    private static final int MIN_SCORE = 1;
    private static final int MAX_SCORE = 5;

    private final EventRatingRepository eventRatingRepository;
    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final EventRatingMapper eventRatingMapper;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.EVENT_RATING_SUMMARY_CACHE, key = "#request.eventId"),
            @CacheEvict(cacheNames = CacheConfig.RECOMMENDATION_BY_ATTENDEE_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.SIMILAR_EVENTS_CACHE, allEntries = true)
    })
    public EventRatingResponse rateEvent(EventRatingRequest request) {
        AttendeeProfile attendee = currentUserProvider.requireAttendee();
        Event event = getEventOrThrow(request.getEventId());

        assertRatable(event, attendee.getId());

        if (eventRatingRepository.existsByEvent_IdAndAttendee_Id(event.getId(), attendee.getId())) {
            throw new DuplicateRatingException(
                    "You have already rated this event. Update your existing rating instead.");
        }

        EventRating rating = new EventRating();
        rating.setEvent(event);
        rating.setAttendee(attendee);
        rating.setScore(validScore(request.getScore()));
        rating.setReview(request.getReview());

        EventRating saved = save(rating);
        log.info("Rating created. eventId={}, attendeeId={}, score={}",
                event.getId(), attendee.getId(), saved.getScore());
        return eventRatingMapper.toDto(saved);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.EVENT_RATING_SUMMARY_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.RECOMMENDATION_BY_ATTENDEE_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.SIMILAR_EVENTS_CACHE, allEntries = true)
    })
    public EventRatingResponse updateRating(Long ratingId, EventRatingUpdateRequest request) {
        EventRating rating = getRatingOrThrow(ratingId);
        assertOwnership(rating);

        if (request.getScore() != null) {
            rating.setScore(validScore(request.getScore()));
        }
        if (request.getReview() != null) {
            rating.setReview(request.getReview());
        }

        EventRating updated = eventRatingRepository.save(rating);
        log.info("Rating updated. ratingId={}, score={}", ratingId, updated.getScore());
        return eventRatingMapper.toDto(updated);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.EVENT_RATING_SUMMARY_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.RECOMMENDATION_BY_ATTENDEE_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.SIMILAR_EVENTS_CACHE, allEntries = true)
    })
    public void deleteRating(Long ratingId) {
        EventRating rating = getRatingOrThrow(ratingId);
        assertOwnership(rating);
        eventRatingRepository.delete(rating);
        log.info("Rating deleted. ratingId={}", ratingId);
    }

    @Override
    @Transactional(readOnly = true)
    public EventRatingResponse getMyRatingForEvent(Long eventId) {
        AttendeeProfile attendee = currentUserProvider.requireAttendee();
        EventRating rating = eventRatingRepository
                .findByEvent_IdAndAttendee_Id(eventId, attendee.getId())
                .orElseThrow(() -> new RatingNotFoundException(
                        "You have not rated event " + eventId + " yet"));
        return eventRatingMapper.toDto(rating);
    }

    @Override
    @Transactional(readOnly = true)
    public PageModel<EventRatingResponse> getRatingsForEvent(Long eventId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<EventRatingResponse> ratings = eventRatingRepository
                .findByEvent_Id(eventId, pageable)
                .map(eventRatingMapper::toDto);
        log.info("Fetched {} ratings for eventId={}", ratings.getNumberOfElements(), eventId);
        return PageModel.from(ratings);
    }

    @Override
    @Transactional(readOnly = true)
    public PageModel<EventRatingResponse> getMyRatings(int page, int size) {
        AttendeeProfile attendee = currentUserProvider.requireAttendee();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<EventRatingResponse> ratings = eventRatingRepository
                .findByAttendee_Id(attendee.getId(), pageable)
                .map(eventRatingMapper::toDto);
        return PageModel.from(ratings);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.EVENT_RATING_SUMMARY_CACHE, key = "#eventId")
    public EventRatingSummaryResponse getEventRatingSummary(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new EventNotFoundException("Event not found with id: " + eventId);
        }

        EventRatingStats stats = eventRatingRepository.findStatsByEventId(eventId)
                .orElse(new EventRatingStats(eventId, 0.0, 0L));

        // Seeded with every star value so the UI renders five bars even when
        // nobody has picked a given score.
        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int score = MIN_SCORE; score <= MAX_SCORE; score++) {
            distribution.put(score, 0L);
        }
        for (Object[] row : eventRatingRepository.findScoreDistribution(eventId)) {
            distribution.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }

        return EventRatingSummaryResponse.builder()
                .eventId(eventId)
                .averageScore(round(stats.averageScore()))
                .totalRatings(stats.totalRatings() == null ? 0L : stats.totalRatings())
                .distribution(distribution)
                .build();
    }

    /**
     * Two gates keep the matrix honest: the event must actually have happened,
     * and the rater must have held a confirmed booking for it. Ratings from
     * people who never attended would propagate through every similarity the
     * recommender computes, so they are rejected at the source rather than
     * filtered later.
     */
    private void assertRatable(Event event, Long attendeeId) {
        if (UNRATABLE_STATUSES.contains(event.getStatus())) {
            throw new RatingNotAllowedException(
                    "Events with status " + event.getStatus() + " cannot be rated");
        }

        if (event.getStartDateTime() != null && event.getStartDateTime().isAfter(LocalDateTime.now())) {
            throw new RatingNotAllowedException(
                    "This event has not started yet — you can rate it once it is under way");
        }

        boolean attended = bookingRepository.existsByEvent_IdAndAttendee_IdAndBookingStatus(
                event.getId(), attendeeId, BookingStatus.CONFIRMED);
        if (!attended) {
            log.warn("Rating rejected — no confirmed booking. eventId={}, attendeeId={}",
                    event.getId(), attendeeId);
            throw new RatingNotAllowedException(
                    "Only attendees with a confirmed booking for this event can rate it");
        }
    }

    private void assertOwnership(EventRating rating) {
        if (currentUserProvider.isAdmin()) {
            return;
        }
        AttendeeProfile attendee = currentUserProvider.requireAttendee();
        if (rating.getAttendee() == null || !attendee.getId().equals(rating.getAttendee().getId())) {
            log.warn("Unauthorised rating access. ratingId={}, attendeeId={}",
                    rating.getId(), attendee.getId());
            throw new AccessDeniedException("You can only modify your own ratings");
        }
    }

    private EventRating save(EventRating rating) {
        try {
            return eventRatingRepository.saveAndFlush(rating);
        } catch (DataIntegrityViolationException ex) {
            // Two concurrent submissions raced past the existsBy check; the
            // unique constraint is the real arbiter.
            log.warn("Unique constraint rejected a duplicate rating. eventId={}, attendeeId={}",
                    rating.getEvent().getId(), rating.getAttendee().getId());
            throw new DuplicateRatingException("You have already rated this event");
        }
    }

    /** Belt to the DTO's braces — an out-of-range score would distort every similarity it touches. */
    private int validScore(Integer score) {
        if (score == null || score < MIN_SCORE || score > MAX_SCORE) {
            throw new IllegalArgumentException(
                    "Score must be between " + MIN_SCORE + " and " + MAX_SCORE);
        }
        return score;
    }

    private Double round(Double value) {
        if (value == null) {
            return 0.0;
        }
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private Event getEventOrThrow(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> {
                    log.error("Event not found for rating. eventId={}", eventId);
                    return new EventNotFoundException("Event not found with id: " + eventId);
                });
    }

    private EventRating getRatingOrThrow(Long ratingId) {
        return eventRatingRepository.findById(ratingId)
                .orElseThrow(() -> new RatingNotFoundException("Rating not found with id: " + ratingId));
    }
}
