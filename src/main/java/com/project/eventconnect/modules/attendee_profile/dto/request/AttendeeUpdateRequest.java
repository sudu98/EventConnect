package com.project.eventconnect.modules.attendee_profile.dto.request;


import com.project.eventconnect.modules.user.enums.Gender;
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
public class AttendeeUpdateRequest implements Serializable {

    private Gender gender;

    @Size(max = 255, message = "Current address must not exceed 255 characters")
    private String currentAddress;

    @Size(max = 70, message = "emergencyContactName must not exceed 70 character")
    private String emergencyContactName;

    @Pattern(regexp = "(\\+)?9[6-9]\\d{8}$", message = "emergencyContactPhone is must be valid")
    private String emergencyContactPhone;
}
