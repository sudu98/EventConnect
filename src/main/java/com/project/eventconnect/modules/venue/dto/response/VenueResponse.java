package com.project.eventconnect.modules.venue.dto.response;


import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class VenueResponse implements Serializable {

    private Long id;

    private String name;

    private String venueImg;

    private String address;

    private String city;

    private String state;

    private String country;

    private String postalCode;

    private Integer capacity;

    private LocalDateTime createdAt;

    private LocalDateTime modifiedAt;
}