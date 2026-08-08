package com.project.eventconnect.modules.attendee_profile.controller;


import com.project.eventconnect.modules.attendee_profile.dto.request.AttendeeProfileRequest;
import com.project.eventconnect.modules.attendee_profile.dto.request.AttendeeUpdateRequest;
import com.project.eventconnect.modules.attendee_profile.dto.response.AttendeeProfileResponse;
import com.project.eventconnect.modules.attendee_profile.service.AttendeeProfileService;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/attendee-profiles")
@RequiredArgsConstructor
public class AttendeeProfileController {

    private final AttendeeProfileService attendeeProfileService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AttendeeProfileResponse> createAttendeeProfile(
            @Valid @RequestPart("data") AttendeeProfileRequest request,
            @RequestPart("profileImage") MultipartFile profileImage
    ) {
        AttendeeProfileResponse response = attendeeProfileService.createAttendeeProfile(request, profileImage);
        return ApiResponse.success(response);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<AttendeeProfileResponse> getAttendeeProfileById(@PathVariable Long id) {
        AttendeeProfileResponse response = attendeeProfileService.getAttendeeProfileById(id);
        return ApiResponse.success(response);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<AttendeeProfileResponse>> getAllAttendeeProfiles(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size)
     {
       PageModel<AttendeeProfileResponse> response = attendeeProfileService.getAttendeeProfile(page, size);
        return ApiResponse.success(response);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<AttendeeProfileResponse> updateAttendeeProfile(
            @PathVariable Long id,
            @Valid @RequestBody AttendeeUpdateRequest request
    ) {
        AttendeeProfileResponse response = attendeeProfileService.updateAttendeeProfile(id, request);
        return ApiResponse.success(response);
    }

}
