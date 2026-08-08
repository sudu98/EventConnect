package com.project.eventconnect.modules.organizer_profile.service;

import com.project.eventconnect.modules.organizer_profile.dto.request.AdminOrganizerStatusRequest;
import com.project.eventconnect.modules.organizer_profile.dto.request.OrganizerRequest;
import com.project.eventconnect.modules.organizer_profile.dto.request.UpdateOrganizerRequest;
import com.project.eventconnect.modules.organizer_profile.dto.response.OrganizerResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.multipart.MultipartFile;

public interface OrganizerService {

    OrganizerResponse createOrganizerProfile(OrganizerRequest request, MultipartFile profileImage, Long userId);

    PageModel<OrganizerResponse> getAllOrganizers(int page, int size);

    OrganizerResponse getOrganizerById(Long organizerId);

    OrganizerResponse updateOrganizerById(Long organizerId, UpdateOrganizerRequest request);

    OrganizerResponse updateUserStatus(Long organizerId, AdminOrganizerStatusRequest request);

    String inactiveOrganizerById(Long id);

}