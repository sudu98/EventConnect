package com.project.eventconnect.modules.rating.repository;

import com.project.eventconnect.modules.rating.dto.projection.EventRatingStats;
import com.project.eventconnect.modules.rating.dto.projection.RatingSignal;
import com.project.eventconnect.modules.rating.entity.EventRating;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EventRatingRepository extends JpaRepository<EventRating, Long> {

    @EntityGraph(attributePaths = {"event", "attendee", "attendee.user"})
    Optional<EventRating> findByEvent_IdAndAttendee_Id(Long eventId, Long attendeeId);

    boolean existsByEvent_IdAndAttendee_Id(Long eventId, Long attendeeId);

    @EntityGraph(attributePaths = {"event", "attendee", "attendee.user"})
    Page<EventRating> findByEvent_Id(Long eventId, Pageable pageable);

    @EntityGraph(attributePaths = {"event", "attendee", "attendee.user"})
    Page<EventRating> findByAttendee_Id(Long attendeeId, Pageable pageable);

    long countByAttendee_Id(Long attendeeId);

    @Query("SELECT r.event.id FROM EventRating r WHERE r.attendee.id = :attendeeId")
    List<Long> findRatedEventIdsByAttendeeId(@Param("attendeeId") Long attendeeId);

    /**
     * The entire user-item matrix in one round trip.
     *
     * <p>Collaborative filtering is inherently global — a user's neighbourhood
     * can only be found by comparing them against everyone else — so there is
     * no useful way to page this. It is loaded as a flat projection and the
     * result is cached at the service layer; see
     * {@link com.project.eventconnect.modules.recommendation.service.RecommendationServiceImpl}.
     */
    @Query("""
           SELECT new com.project.eventconnect.modules.rating.dto.projection.RatingSignal(
                  a.id, e.id, r.score, c.id, o.id)
           FROM EventRating r
           JOIN r.attendee a
           JOIN r.event e
           LEFT JOIN e.category c
           LEFT JOIN e.organizer o
           """)
    List<RatingSignal> findAllSignals();

    @Query("""
           SELECT new com.project.eventconnect.modules.rating.dto.projection.EventRatingStats(
                  r.event.id, AVG(r.score), COUNT(r))
           FROM EventRating r
           WHERE r.event.id = :eventId
           GROUP BY r.event.id
           """)
    Optional<EventRatingStats> findStatsByEventId(@Param("eventId") Long eventId);

    /** Rows of {@code [score, count]} — the star histogram for one event. */
    @Query("SELECT r.score, COUNT(r) FROM EventRating r WHERE r.event.id = :eventId GROUP BY r.score")
    List<Object[]> findScoreDistribution(@Param("eventId") Long eventId);
}
