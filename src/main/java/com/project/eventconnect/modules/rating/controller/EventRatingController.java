package com.project.eventconnect.modules.rating.controller;

import com.project.eventconnect.modules.rating.dto.request.EventRatingRequest;
import com.project.eventconnect.modules.rating.dto.request.EventRatingUpdateRequest;
import com.project.eventconnect.modules.rating.dto.response.EventRatingResponse;
import com.project.eventconnect.modules.rating.dto.response.EventRatingSummaryResponse;
import com.project.eventconnect.modules.rating.service.EventRatingService;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Ratings are both a product feature and the training data for
 * {@link com.project.eventconnect.modules.recommendation.service.RecommendationService}.
 *
 * <p>Write endpoints always act as the authenticated attendee — the caller
 * never supplies an attendee id, so nobody can rate on someone else's behalf
 * and tilt their recommendations.
 */
@RestController
@RequestMapping("/api/v1/ratings")
@RequiredArgsConstructor
public class EventRatingController {

    private final EventRatingService eventRatingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<EventRatingResponse> rateEvent(@Valid @RequestBody EventRatingRequest request) {
        return ApiResponse.success(eventRatingService.rateEvent(request));
    }

    @PutMapping("/{ratingId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<EventRatingResponse> updateRating(
            @PathVariable Long ratingId,
            @Valid @RequestBody EventRatingUpdateRequest request) {
        return ApiResponse.success(eventRatingService.updateRating(ratingId, request));
    }

    @DeleteMapping("/{ratingId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<String> deleteRating(@PathVariable Long ratingId) {
        eventRatingService.deleteRating(ratingId);
        return ApiResponse.success("Rating deleted successfully");
    }

    @GetMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<EventRatingResponse>> getMyRatings(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.success(eventRatingService.getMyRatings(page, size));
    }

    @GetMapping("/me/events/{eventId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<EventRatingResponse> getMyRatingForEvent(@PathVariable Long eventId) {
        return ApiResponse.success(eventRatingService.getMyRatingForEvent(eventId));
    }

    /** Public — anyone browsing an event can read its reviews. */
    @GetMapping("/events/{eventId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<EventRatingResponse>> getRatingsForEvent(
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.success(eventRatingService.getRatingsForEvent(eventId, page, size));
    }

    /** Public — average, count and star histogram for one event. */
    @GetMapping("/events/{eventId}/summary")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<EventRatingSummaryResponse> getEventRatingSummary(@PathVariable Long eventId) {
        return ApiResponse.success(eventRatingService.getEventRatingSummary(eventId));
    }
}
