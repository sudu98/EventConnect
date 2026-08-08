package com.project.eventconnect.modules.recommendation.dto.response;

import com.project.eventconnect.modules.event.dto.response.EventResponseDto;
import com.project.eventconnect.modules.recommendation.enums.RecommendationStrategy;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendedEventResponse implements Serializable {

    private EventResponseDto event;

    /** What the engine thinks this attendee would rate the event, on the 1..5 scale. */
    private Double predictedRating;

    /**
     * 0..1 — the weight of evidence behind {@link #predictedRating}, not its
     * magnitude. Low confidence means the score came from a thin neighbourhood
     * or a fallback, and the UI may want to say so.
     */
    private Double confidence;

    private RecommendationStrategy strategy;

    /** Human-readable justification, safe to show verbatim. */
    private String reason;
}
