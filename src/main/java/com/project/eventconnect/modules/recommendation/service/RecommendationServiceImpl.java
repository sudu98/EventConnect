package com.project.eventconnect.modules.recommendation.service;

import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.attendee_profile.exception.AttendeeProfileNotFoundException;
import com.project.eventconnect.modules.attendee_profile.repository.AttendeeProfileRepository;
import com.project.eventconnect.modules.recommendation.config.RecommendationProperties;
import com.project.eventconnect.modules.recommendation.dto.response.RecommendedEventResponse;
import com.project.eventconnect.modules.recommendation.dto.response.SimilarEventResponse;
import com.project.eventconnect.shared.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Front door for recommendations: resolves who is asking, enforces who may ask
 * about whom, and hands the actual work to {@link RecommendationProvider}.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    private final RecommendationProvider recommendationProvider;
    private final CurrentUserProvider currentUserProvider;
    private final AttendeeProfileRepository attendeeProfileRepository;
    private final RecommendationProperties properties;

    @Override
    public List<RecommendedEventResponse> recommendForCurrentAttendee(Integer limit) {
        AttendeeProfile attendee = currentUserProvider.requireAttendee();
        return recommendationProvider.recommendFor(attendee.getId(), resolveLimit(limit));
    }

    @Override
    public List<RecommendedEventResponse> recommendForAttendee(Long attendeeId, Integer limit) {
        // Someone else's recommendations reveal their rating history, so this is
        // admin-only regardless of what the URL says.
        if (!currentUserProvider.isAdmin()) {
            AttendeeProfile caller = currentUserProvider.requireAttendee();
            if (!caller.getId().equals(attendeeId)) {
                log.warn("Attendee {} tried to read recommendations for attendee {}", caller.getId(), attendeeId);
                throw new AccessDeniedException("You can only view your own recommendations");
            }
        }

        if (!attendeeProfileRepository.existsById(attendeeId)) {
            throw new AttendeeProfileNotFoundException("Attendee profile not found with id: " + attendeeId);
        }
        return recommendationProvider.recommendFor(attendeeId, resolveLimit(limit));
    }

    @Override
    public List<SimilarEventResponse> findSimilarEvents(Long eventId, Integer limit) {
        return recommendationProvider.similarTo(eventId, resolveLimit(limit));
    }

    private int resolveLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return properties.getDefaultLimit();
        }
        return Math.min(limit, properties.getMaxLimit());
    }
}
