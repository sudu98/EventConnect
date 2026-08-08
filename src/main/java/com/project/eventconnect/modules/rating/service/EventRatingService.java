package com.project.eventconnect.modules.rating.service;

import com.project.eventconnect.modules.rating.dto.request.EventRatingRequest;
import com.project.eventconnect.modules.rating.dto.request.EventRatingUpdateRequest;
import com.project.eventconnect.modules.rating.dto.response.EventRatingResponse;
import com.project.eventconnect.modules.rating.dto.response.EventRatingSummaryResponse;
import com.project.eventconnect.shared.resource.PageModel;

public interface EventRatingService {

    EventRatingResponse rateEvent(EventRatingRequest request);

    EventRatingResponse updateRating(Long ratingId, EventRatingUpdateRequest request);

    void deleteRating(Long ratingId);

    EventRatingResponse getMyRatingForEvent(Long eventId);

    PageModel<EventRatingResponse> getRatingsForEvent(Long eventId, int page, int size);

    PageModel<EventRatingResponse> getMyRatings(int page, int size);

    EventRatingSummaryResponse getEventRatingSummary(Long eventId);
}
