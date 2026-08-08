package com.project.eventconnect.modules.event.dto.response;


import com.project.eventconnect.modules.event.enums.EventStatus;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventResponseDto implements Serializable {

    private Long id;

    private String title;

    private String description;

    /**
     * Square thumbnail. Create requires one and it is stored on the entity, but
     * until this field existed nothing could read it back — every client had to
     * fall back to the wide banner for thumbnails.
     */
    private String eventImg;

    private String bannerImageUrl;

    private Long organizerId;

    private String organizerBusinessName;

    private String categoryName;

    private String categorySlug;

    private String venueName;

    private String venueAddress;

    private LocalDateTime startDateTime;

    private LocalDateTime endDateTime;

    private EventStatus status;

    private Long ticketLimit;

    private BigDecimal basePrice;

    private LocalDateTime createdAt;

    private LocalDateTime modifiedAt;
}