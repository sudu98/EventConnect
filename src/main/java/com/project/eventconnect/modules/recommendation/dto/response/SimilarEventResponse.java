package com.project.eventconnect.modules.recommendation.dto.response;

import com.project.eventconnect.modules.event.dto.response.EventResponseDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * An "attendees who liked this also liked" entry.
 *
 * <p>Distinct from {@link RecommendedEventResponse} because the number means
 * something different: this is item-item similarity, not a predicted rating.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimilarEventResponse implements Serializable {

    private EventResponseDto event;

    /** Adjusted-cosine similarity to the anchor event, 0..1 after filtering. */
    private Double similarity;

    private String reason;
}
