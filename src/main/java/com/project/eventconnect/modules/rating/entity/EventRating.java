package com.project.eventconnect.modules.rating.entity;

import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.shared.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A single attendee's rating of a single event — the raw signal the
 * collaborative filtering engine learns from.
 *
 * <p>The unique constraint on (event_id, attendee_id) is what keeps the
 * user-item matrix well formed: one opinion per attendee per event. Without it
 * a user could stack duplicate ratings and skew every similarity computed
 * against them.
 */
@Entity
@Table(
        name = "event_ratings",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_event_rating_event_attendee",
                columnNames = {"event_id", "attendee_id"}
        ),
        indexes = {
                @Index(name = "idx_event_rating_event", columnList = "event_id"),
                @Index(name = "idx_event_rating_attendee", columnList = "attendee_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventRating extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attendee_id", nullable = false)
    private AttendeeProfile attendee;

    /** 1..5 stars. Validated at the DTO boundary and again in the service. */
    @Column(name = "score", nullable = false)
    private Integer score;

    @Column(name = "review", length = 1000)
    private String review;
}
