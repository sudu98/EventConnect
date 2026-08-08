package com.project.eventconnect.modules.organizer_profile.entity;


import com.project.eventconnect.modules.organizer_profile.enums.OrganizerStatus;
import com.project.eventconnect.modules.organizer_profile.enums.OrganizerType;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.shared.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
public class Organizer extends BaseEntity {


    @Column(name = "profile_image_url")
    private String profileImageUrl;

    @Column(name= "business_name", nullable = false)
    private String businessName;

    @Column(name = "business_email", nullable = false)
    private String businessEmail;

    @Column(name ="phone_number", nullable = false)
    private String phoneNum;

    @Column(name = "organizer_type")
    @Enumerated(EnumType.STRING)
    private OrganizerType organizerType = OrganizerType.BUSINESS;

    @Column(name = "organizer_status")
    @Enumerated(EnumType.STRING)
    private OrganizerStatus organizerStatus = OrganizerStatus.INACTIVE;

    @Column(name = "pan_number", nullable = false)
    private Long panNumber;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "city_name", nullable = false)
    private String city;

    @Column(name = "country_name", nullable = false)
    private String country;

    @Column(name = "website_url")
    private String websiteUrl;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;
}