package com.project.eventconnect.modules.organizer_profile.controller;


import com.project.eventconnect.modules.organizer_profile.dto.request.AdminOrganizerStatusRequest;
import com.project.eventconnect.modules.organizer_profile.dto.request.OrganizerRequest;
import com.project.eventconnect.modules.organizer_profile.dto.request.UpdateOrganizerRequest;
import com.project.eventconnect.modules.organizer_profile.dto.response.OrganizerResponse;
import com.project.eventconnect.modules.organizer_profile.service.OrganizerService;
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
@RequiredArgsConstructor
@RequestMapping("/api/v1/organizer")
public class OrganizerController {

    private final OrganizerService organizerService;

    @PostMapping(value = "/{userId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrganizerResponse> createOrganizerProfile(
            @Valid @RequestPart("data") OrganizerRequest request,
            @RequestPart("profileImage") MultipartFile profileImage,
            @PathVariable Long userId
    ) {
        OrganizerResponse response = organizerService.createOrganizerProfile(request, profileImage, userId);
        return ApiResponse.success(response);
    }

    @GetMapping("/all-organizers")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<OrganizerResponse>> getAllOrganizers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        PageModel<OrganizerResponse> organizers = organizerService.getAllOrganizers(page, size);
        return ApiResponse.success(organizers);
    }

    @GetMapping("/organizers/{organizerId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<OrganizerResponse> getOrganizerById(@PathVariable Long organizerId) {
        return ApiResponse.success(organizerService.getOrganizerById(organizerId));
    }

    @PutMapping("/organizers/{organizerId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<OrganizerResponse> updateOrganizerById(
            @PathVariable Long organizerId,
            @RequestBody @Valid UpdateOrganizerRequest request) {
        return ApiResponse.success(organizerService.updateOrganizerById(organizerId, request));
    }

    @PatchMapping("/admin/organizers/{organizerId}/status")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<OrganizerResponse> updateStatusAdmin(
            @PathVariable Long organizerId,
            @RequestBody @Valid AdminOrganizerStatusRequest request) {
        return ApiResponse.success(organizerService.updateUserStatus(organizerId, request));
    }

    @PatchMapping("/organizers/{id}/deactive")
    @ResponseStatus(HttpStatus.OK)
    public String inactiveOrganizer(@PathVariable Long id) {
        return organizerService.inactiveOrganizerById(id);
    }

}
