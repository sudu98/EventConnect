package com.project.eventconnect.modules.organizer_profile.dto.request;


import com.project.eventconnect.modules.organizer_profile.enums.OrganizerType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class OrganizerRequest implements Serializable {

    @NotBlank(message = "business name is required")
    private String businessName;

    @NotBlank(message = "business email is required")
    @Email(message = "Email should be valid")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}$", message = "Please provide a valid email address")
    private String businessEmail;

    @NotBlank(message = "Phone number required")
    @Size(max = 10, message = "please enter valid phone number")
    private String phoneNum;

    private OrganizerType organizerType;

    @NotNull(message = "PAN number is required")
    @Min(value = 100000000, message = "PAN number must be at least 9 digits")
    @Max(value = 999999999, message = "PAN number must be at most 9 digits")
    private Long panNumber;

    @Size(max = 2048, message = "Website URL is too long")
    @Pattern(
            regexp = "^(https?://)?([\\w-]+\\.)+[\\w-]{2,}(/.*)?$",
            message = "Invalid website URL format"
    )
    private String websiteUrl;

    @NotBlank(message = "Address is required")
    private String address;

    @NotBlank(message = "City is required")
    private String city;

    @NotBlank(message = "Country is required")
    private String country;
}