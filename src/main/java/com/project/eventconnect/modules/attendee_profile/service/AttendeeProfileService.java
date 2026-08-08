package com.project.eventconnect.modules.attendee_profile.service;

import com.project.eventconnect.modules.attendee_profile.dto.request.AttendeeProfileRequest;
import com.project.eventconnect.modules.attendee_profile.dto.request.AttendeeUpdateRequest;
import com.project.eventconnect.modules.attendee_profile.dto.response.AttendeeProfileResponse;
import com.project.eventconnect.shared.resource.PageModel;
import org.springframework.web.multipart.MultipartFile;

public interface AttendeeProfileService {

    AttendeeProfileResponse createAttendeeProfile(AttendeeProfileRequest request, MultipartFile profileImage);

    AttendeeProfileResponse getAttendeeProfileById(Long id);

    PageModel<AttendeeProfileResponse> getAttendeeProfile(int page, int size);

    AttendeeProfileResponse updateAttendeeProfile(Long id, AttendeeUpdateRequest request);


}