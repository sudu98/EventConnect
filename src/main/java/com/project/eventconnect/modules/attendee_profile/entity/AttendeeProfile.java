package com.project.eventconnect.modules.attendee_profile.entity;


import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.enums.Gender;
import com.project.eventconnect.shared.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class AttendeeProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender")
    private Gender gender;

    @Column(name = "current_address")
    private String currentAddress;

    @Column(name = "profile_image_url", nullable = true)
    private String profileImageUrl;

    @Column(name = "emergency_contact_Name")
    private String emergencyContactName;

    @Column(name = "emergency_contact_Phone")
    private String emergencyContactPhone;

}