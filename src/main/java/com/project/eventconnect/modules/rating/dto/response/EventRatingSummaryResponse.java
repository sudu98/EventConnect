package com.project.eventconnect.modules.rating.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventRatingSummaryResponse implements Serializable {

    private Long eventId;

    /** Arithmetic mean of every score, rounded to two decimals. 0 when unrated. */
    private Double averageScore;

    private Long totalRatings;

    /** Star histogram, always keyed 1..5 so the UI can render empty bars. */
    private Map<Integer, Long> distribution;
}
