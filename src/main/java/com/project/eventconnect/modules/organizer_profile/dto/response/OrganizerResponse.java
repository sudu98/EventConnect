package com.project.eventconnect.modules.organizer_profile.dto.response;


import com.project.eventconnect.modules.organizer_profile.enums.OrganizerStatus;
import com.project.eventconnect.modules.organizer_profile.enums.OrganizerType;
import com.project.eventconnect.shared.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class OrganizerResponse implements Serializable {

    private Long id;

    private Long userId;

    private String firstName;

    private String lastName;

    private String email;

    private Role role;

    private String businessName;

    private String businessEmail;

    private String phoneNum;

    private OrganizerType organizerType;

    private OrganizerStatus organizerStatus;

    private Long panNumber;

    private String address;

    private String city;

    private String country;

    private String websiteUrl;

    private String profileImageUrl;

    private LocalDateTime createdAt;

    private LocalDateTime modifiedAt;
}