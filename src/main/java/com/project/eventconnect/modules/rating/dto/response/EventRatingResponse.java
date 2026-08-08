package com.project.eventconnect.modules.rating.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventRatingResponse implements Serializable {

    private Long id;

    private Long eventId;

    private String eventTitle;

    private Long attendeeId;

    private String attendeeName;

    private Integer score;

    private String review;

    private LocalDateTime createdAt;

    private LocalDateTime modifiedAt;
}
