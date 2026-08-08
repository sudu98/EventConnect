package com.project.eventconnect.modules.attendee_profile.dto.response;


import com.project.eventconnect.modules.user.enums.Gender;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AttendeeProfileResponse implements Serializable {
    private long attendeeProfileId;

    private long userId;

    private String firstName;

    private String lastName;

    private String  email;

    private Gender gender;

    private String currentAddress;

    private String profileImageUrl;

    private String emergencyContactName;

    private String emergencyContactPhone;

    private LocalDateTime createdAt;

    private LocalDateTime modifiedAt;

}