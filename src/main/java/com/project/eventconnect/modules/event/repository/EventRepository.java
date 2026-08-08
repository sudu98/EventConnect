package com.project.eventconnect.modules.event.repository;


import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.event.enums.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long>,
        JpaSpecificationExecutor<Event> {

    List<Event> findTop10ByStatusInAndStartDateTimeAfterOrderByStartDateTimeAsc(
            List<EventStatus> statuses, LocalDateTime now);

    Optional<Event> findByIdAndStatus(Long id, EventStatus status);

    Optional<Event> findByIdAndStatusNot(Long id, EventStatus status);

    Page<Event> findByStatusNot(EventStatus status, Pageable pageable);


    @Query("SELECT COUNT(e) FROM Event e")
    long totalEvents();

    @Query("""
                SELECT COUNT(e)
                FROM Event e
                WHERE e.startDateTime > CURRENT_TIMESTAMP
            """)
    long upcomingEvents();
    @Query("""
    SELECT COALESCE(SUM(e.ticketLimit), 0)
    FROM Event e
    WHERE e.status = 'UPCOMING'
""")
    long totalTicketLimit();

    @Query("SELECT COUNT(e) FROM Event e WHERE e.organizer.id = :organizerId")
    long countByOrganizerId(@Param("organizerId") Long organizerId);

    @Query("SELECT COUNT(e) FROM Event e WHERE e.organizer.id = :organizerId AND e.startDateTime > CURRENT_TIMESTAMP")
    long countUpcomingEventsByOrganizerId(@Param("organizerId") Long organizerId);

    @Query("SELECT COUNT(e) FROM Event e WHERE e.organizer.id = :organizerId AND e.endDateTime < CURRENT_TIMESTAMP")
    long countPastEventsByOrganizerId(@Param("organizerId") Long organizerId);

    List<Event> findByOrganizerId(Long organizerId);

    /**
     * The pool the recommender scores: events an attendee could still attend
     * and has neither rated nor booked.
     *
     * <p>{@code excludedEventIds} must never be empty — JPQL has no valid
     * rendering of {@code NOT IN ()} — so callers pad it with a sentinel id.
     * Relations are fetched up front because every surviving candidate is
     * mapped to a response, and lazy-loading them one by one afterwards is the
     * classic N+1.
     */
    @Query("""
           SELECT e FROM Event e
           LEFT JOIN FETCH e.category
           LEFT JOIN FETCH e.venue
           LEFT JOIN FETCH e.organizer
           WHERE e.status = :status
             AND e.startDateTime > :from
             AND e.id NOT IN :excludedEventIds
           ORDER BY e.startDateTime ASC
           """)
    List<Event> findRecommendationCandidates(
            @Param("status") EventStatus status,
            @Param("from") LocalDateTime from,
            @Param("excludedEventIds") Collection<Long> excludedEventIds,
            Pageable pageable
    );

    @Query("""
           SELECT e FROM Event e
           LEFT JOIN FETCH e.category
           LEFT JOIN FETCH e.venue
           LEFT JOIN FETCH e.organizer
           WHERE e.id IN :ids
           """)
    List<Event> findAllWithRelationsByIdIn(@Param("ids") Collection<Long> ids);
}