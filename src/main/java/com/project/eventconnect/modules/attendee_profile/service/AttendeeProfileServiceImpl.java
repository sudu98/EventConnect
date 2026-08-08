package com.project.eventconnect.modules.attendee_profile.service;

import com.project.eventconnect.modules.attendee_profile.dto.request.AttendeeProfileRequest;
import com.project.eventconnect.modules.attendee_profile.dto.request.AttendeeUpdateRequest;
import com.project.eventconnect.modules.attendee_profile.dto.response.AttendeeProfileResponse;
import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.attendee_profile.exception.AttendeeProfileNotFoundException;
import com.project.eventconnect.modules.attendee_profile.exception.AttendeeProfileValidationException;
import com.project.eventconnect.modules.attendee_profile.mapper.AttendeeProfileMapper;
import com.project.eventconnect.modules.attendee_profile.repository.AttendeeProfileRepository;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.exception.UserNotFoundException;
import com.project.eventconnect.modules.user.repository.UserRepository;
import com.project.eventconnect.shared.enums.Role;
import com.project.eventconnect.shared.resource.PageModel;
import com.project.eventconnect.shared.service.ImageStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class AttendeeProfileServiceImpl implements AttendeeProfileService {

    private static final String TEMP_PROFILE_IMAGE = "pending";

    private final AttendeeProfileRepository attendeeProfileRepository;
    private final AttendeeProfileMapper attendeeProfileMapper;
    private final UserRepository userRepository;
    private final ImageStorageService imageStorageService;

    @Override
    public AttendeeProfileResponse createAttendeeProfile(AttendeeProfileRequest request, MultipartFile profileImage) {
        Long userId = request.getUserId();
        log.info("Creating or updating attendee profile for userId: {}", userId);

        if (profileImage == null || profileImage.isEmpty()) {
            throw new AttendeeProfileValidationException("Profile image is required");
        }

        User user = getUserOrThrow(userId);
        if (user.getRoleRequest() != Role.ATTENDEE) {
            log.error("Attendee profile creation not allowed for role {}. userId={}", user.getRoleRequest(), userId);
            throw new AttendeeProfileValidationException("Only users with role ATTENDEE can create attendee profiles.");
        }

        // Upsert: Find auto-created/existing profile for this user or instantiate a new one
        AttendeeProfile attendeeProfile = attendeeProfileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    AttendeeProfile newProfile = new AttendeeProfile();
                    newProfile.setUser(user);
                    return newProfile;
                });

        attendeeProfile.setUser(user);
        attendeeProfile.setGender(request.getGender());
        attendeeProfile.setCurrentAddress(request.getCurrentAddress());
        attendeeProfile.setEmergencyContactName(request.getEmergencyContactName());
        attendeeProfile.setEmergencyContactPhone(request.getEmergencyContactPhone());
        attendeeProfile.setProfileImageUrl(TEMP_PROFILE_IMAGE);

        AttendeeProfile savedAttendeeProfile = attendeeProfileRepository.save(attendeeProfile);
        String objectName = imageStorageService.uploadAttendeeProfileImage(savedAttendeeProfile.getId(), profileImage);
        savedAttendeeProfile.setProfileImageUrl(objectName);
        log.info("Successfully created/updated attendee profile for userId: {}", userId);

        return attendeeProfileMapper.toDto(savedAttendeeProfile);
    }

    @Override
    public AttendeeProfileResponse getAttendeeProfileById(Long id) {
        AttendeeProfile attendeeProfile = findAttendeeProfileByIdOrThrow(id);
        log.info("Attendee profile fetched successfully with id: {}", id);
        return attendeeProfileMapper.toDto(attendeeProfile);
    }

    @Override
    public PageModel<AttendeeProfileResponse> getAttendeeProfile(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));
        Page<AttendeeProfileResponse> result = attendeeProfileRepository.findAll(pageable).map(attendeeProfileMapper::toDto);
        log.info("Attendee profiles fetched successfully. Total elements: {}", result.getTotalElements());
        return PageModel.from(result);
    }

    @Override
    public AttendeeProfileResponse updateAttendeeProfile(Long id, AttendeeUpdateRequest request) {
        AttendeeProfile existingAttendeeProfile = findAttendeeProfileByIdOrThrow(id);
        attendeeProfileMapper.updateEntityFromDto(request, existingAttendeeProfile);
        AttendeeProfile updatedAttendeeProfile = attendeeProfileRepository.save(existingAttendeeProfile);
        log.info("Attendee profile updated successfully with id: {}", id);
        return attendeeProfileMapper.toDto(updatedAttendeeProfile);
    }

    private AttendeeProfile findAttendeeProfileByIdOrThrow(Long id) {
        return attendeeProfileRepository.findById(id)
                .or(() -> attendeeProfileRepository.findByUserId(id))
                .orElseThrow(() -> {
                    log.error("Attendee profile not found with id or userId: {}", id);
                    return new AttendeeProfileNotFoundException("Attendee profile not found with id: " + id);
                });
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("User not found with id: {}", userId);
                    return new UserNotFoundException(userId);
                });
    }
}