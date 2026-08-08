package com.project.eventconnect.modules.attendee_profile.mapper;

import com.project.eventconnect.modules.attendee_profile.dto.request.AttendeeProfileRequest;
import com.project.eventconnect.modules.attendee_profile.dto.request.AttendeeUpdateRequest;
import com.project.eventconnect.modules.attendee_profile.dto.response.AttendeeProfileResponse;
import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.user.entity.User;

import org.springframework.stereotype.Component;


@Component

public class AttendeeProfileMapper {
    public AttendeeProfileResponse toDto(AttendeeProfile attendeeProfile) {
        if (attendeeProfile == null) {
            return null;
        }

        AttendeeProfileResponse response = new AttendeeProfileResponse();
        response.setAttendeeProfileId(attendeeProfile.getId());

        if (attendeeProfile.getUser() != null) response.setUserId(attendeeProfile.getUser().getId());

        User user = attendeeProfile.getUser();

        if (user != null) {
            response.setFirstName(user.getFirstName());
            response.setLastName(user.getLastName());
            response.setEmail(user.getEmail());
        } else {
            response.setFirstName(null);
            response.setLastName(null);
            response.setEmail(null);
        }
        response.setGender(attendeeProfile.getGender());
        response.setCurrentAddress(attendeeProfile.getCurrentAddress());
        response.setProfileImageUrl(attendeeProfile.getProfileImageUrl());
        response.setEmergencyContactName(attendeeProfile.getEmergencyContactName());
        response.setEmergencyContactPhone(attendeeProfile.getEmergencyContactPhone());
        response.setCreatedAt(attendeeProfile.getCreatedAt());
        response.setModifiedAt(attendeeProfile.getModifiedAt());

        return response;
    }

    public AttendeeProfile toEntity(AttendeeProfileRequest request) {
        if (request == null) {
            return null;
        }

        AttendeeProfile attendeeProfile = new AttendeeProfile();
        attendeeProfile.setGender(request.getGender());
        attendeeProfile.setCurrentAddress(request.getCurrentAddress());
        // profileImageUrl is set by the service after uploading via MultipartFile
        attendeeProfile.setEmergencyContactName(request.getEmergencyContactName());
        attendeeProfile.setEmergencyContactPhone(request.getEmergencyContactPhone());

        return attendeeProfile;
    }

    public void updateEntityFromDto(AttendeeUpdateRequest request, AttendeeProfile attendeeProfile) {
        if (request == null || attendeeProfile == null) {
            return;
        }
        if (request.getGender() != null) {
            attendeeProfile.setGender(request.getGender());
        }
        if (request.getCurrentAddress() != null) {
            attendeeProfile.setCurrentAddress(request.getCurrentAddress());
        }
        // profileImageUrl is updated only via dedicated image upload endpoint (MultipartFile)
        if (request.getEmergencyContactName() != null) {
            attendeeProfile.setEmergencyContactName(request.getEmergencyContactName());
        }
        if (request.getEmergencyContactPhone() != null) {
            attendeeProfile.setEmergencyContactPhone(request.getEmergencyContactPhone());
        }
    }
}