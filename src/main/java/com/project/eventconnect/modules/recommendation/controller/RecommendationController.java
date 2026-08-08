package com.project.eventconnect.modules.recommendation.controller;

import com.project.eventconnect.modules.recommendation.dto.response.RecommendedEventResponse;
import com.project.eventconnect.modules.recommendation.dto.response.SimilarEventResponse;
import com.project.eventconnect.modules.recommendation.service.RecommendationService;
import com.project.eventconnect.shared.resource.ApiResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Read-only surface over the collaborative filtering engine.
 *
 * <p>Every entry carries the strategy and confidence that produced it, so a
 * client can distinguish a genuine neighbourhood prediction from a
 * popularity fallback and present them differently.
 */
@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    /** Personalised upcoming events for the signed-in attendee. */
    @GetMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<RecommendedEventResponse>> getMyRecommendations(
            @RequestParam(required = false) @Min(1) @Max(50) Integer limit) {
        return ApiResponse.success(recommendationService.recommendForCurrentAttendee(limit));
    }

    /** Admin view of what another attendee would be shown. */
    @GetMapping("/attendees/{attendeeId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<RecommendedEventResponse>> getRecommendationsForAttendee(
            @PathVariable Long attendeeId,
            @RequestParam(required = false) @Min(1) @Max(50) Integer limit) {
        return ApiResponse.success(recommendationService.recommendForAttendee(attendeeId, limit));
    }

    /**
     * Public — item-based neighbours of one event. Empty until the anchor event
     * has ratings to correlate against.
     */
    @GetMapping("/events/{eventId}/similar")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<SimilarEventResponse>> getSimilarEvents(
            @PathVariable Long eventId,
            @RequestParam(required = false) @Min(1) @Max(50) Integer limit) {
        return ApiResponse.success(recommendationService.findSimilarEvents(eventId, limit));
    }
}
