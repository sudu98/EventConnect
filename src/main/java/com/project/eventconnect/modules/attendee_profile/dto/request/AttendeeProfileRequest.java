package com.project.eventconnect.modules.attendee_profile.dto.request;


import com.project.eventconnect.modules.user.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AttendeeProfileRequest implements Serializable {
    @NotNull(message = "User id is required")
    private Long userId;

    @NotNull(message = "Gender is required")
    private Gender gender;

    @NotBlank(message = "Current address is required")
    @Size(max = 255, message = "Current address must not exceed 255 characters")
    private String currentAddress;

    @NotBlank(message = "emergencyContactName is required")
    @Size(max = 70, message = "emergencyContactName must not exceed 70 character")
    private String emergencyContactName;

    @NotBlank(message = "emergencyContactPhone is required")
    @Pattern(regexp = "(\\+)?9[6-9]\\d{8}$", message = "emergencyContactPhone is must be valid")

    private String emergencyContactPhone;
}