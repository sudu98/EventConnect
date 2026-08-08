package com.project.eventconnect.modules.recommendation.service;

import com.project.eventconnect.modules.recommendation.dto.response.RecommendedEventResponse;
import com.project.eventconnect.modules.recommendation.dto.response.SimilarEventResponse;

import java.util.List;

public interface RecommendationService {

    /** Personalised upcoming events for the authenticated attendee. */
    List<RecommendedEventResponse> recommendForCurrentAttendee(Integer limit);

    /** The same, for an arbitrary attendee. Callers must be admins. */
    List<RecommendedEventResponse> recommendForAttendee(Long attendeeId, Integer limit);

    /** "Attendees who liked this also liked" for one event. */
    List<SimilarEventResponse> findSimilarEvents(Long eventId, Integer limit);
}
