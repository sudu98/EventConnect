package com.project.eventconnect.modules.venue.dto.request;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateVenueRequest implements Serializable {

    @Size(max = 120, message = "Venue name must be at most 120 characters")
    private String name;

    @Size(max = 255, message = "Address must be at most 255 characters")
    private String address;

    @Size(max = 80, message = "City must be at most 80 characters")
    private String city;

    @Size(max = 80, message = "State must be at most 80 characters")
    private String state;

    @Size(max = 80, message = "Country must be at most 80 characters")
    private String country;

    @Size(max = 20, message = "Postal code must be at most 20 characters")
    private String postalCode;

    @Min(value = 1, message = "Capacity must be at least 1")
    private Integer capacity;
}
