package com.project.eventconnect.modules.rating.mapper;

import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.rating.dto.response.EventRatingResponse;
import com.project.eventconnect.modules.rating.entity.EventRating;
import com.project.eventconnect.modules.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class EventRatingMapper {

    public EventRatingResponse toDto(EventRating rating) {
        if (rating == null) {
            return null;
        }

        Event event = rating.getEvent();
        AttendeeProfile attendee = rating.getAttendee();
        User user = attendee != null ? attendee.getUser() : null;

        return EventRatingResponse.builder()
                .id(rating.getId())
                .eventId(event != null ? event.getId() : null)
                .eventTitle(event != null ? event.getTitle() : null)
                .attendeeId(attendee != null ? attendee.getId() : null)
                .attendeeName(displayName(user))
                .score(rating.getScore())
                .review(rating.getReview())
                .createdAt(rating.getCreatedAt())
                .modifiedAt(rating.getModifiedAt())
                .build();
    }

    private String displayName(User user) {
        if (user == null) {
            return null;
        }
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
