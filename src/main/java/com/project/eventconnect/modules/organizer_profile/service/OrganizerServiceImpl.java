package com.project.eventconnect.modules.organizer_profile.service;

import com.project.eventconnect.config.cache_config.CacheConfig;
import com.project.eventconnect.modules.organizer_profile.dto.request.AdminOrganizerStatusRequest;
import com.project.eventconnect.modules.organizer_profile.dto.request.OrganizerRequest;
import com.project.eventconnect.modules.organizer_profile.dto.request.UpdateOrganizerRequest;
import com.project.eventconnect.modules.organizer_profile.dto.response.OrganizerResponse;
import com.project.eventconnect.modules.organizer_profile.entity.Organizer;
import com.project.eventconnect.modules.organizer_profile.enums.OrganizerStatus;
import com.project.eventconnect.modules.organizer_profile.exception.OrganizerNotFoundException;
import com.project.eventconnect.modules.organizer_profile.exception.OrganizerValidationException;
import com.project.eventconnect.modules.organizer_profile.mapper.OrganizerMapper;
import com.project.eventconnect.modules.organizer_profile.repository.OrganizerRepository;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.exception.UserNotFoundException;
import com.project.eventconnect.modules.user.repository.UserRepository;
import com.project.eventconnect.shared.enums.Role;
import com.project.eventconnect.shared.resource.PageModel;
import com.project.eventconnect.shared.service.ImageStorageService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Objects;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrganizerServiceImpl implements OrganizerService {

    private static final String TEMP_PROFILE_IMAGE = "pending";

    private final OrganizerRepository organizerRepository;
    private final OrganizerMapper organizerMapper;
    private final UserRepository userRepository;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = CacheConfig.ORGANIZER_BY_ID_CACHE, key = "#result.id"),
            evict = @CacheEvict(cacheNames = CacheConfig.ORGANIZER_LIST_CACHE, allEntries = true)
    )
    public OrganizerResponse createOrganizerProfile(OrganizerRequest request, MultipartFile profileImage, Long userId) {

        if (profileImage == null || profileImage.isEmpty()) {
            throw new OrganizerValidationException("Profile image is required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("User not found with id={}", userId);
                    return new UserNotFoundException(userId);
                });
        if (user.getRoleRequest() != Role.ORGANIZER) {
            log.error("Organizer profile not allowed for role {}. userId={}", user.getRoleRequest(), userId);
            throw new OrganizerValidationException("Only users with role ORGANIZER can create organizer profiles.");
        }

        final String businessEmail = normalizeEmail(request.getBusinessEmail());

        Organizer organizer = organizerRepository.findByUser_Id(userId)
                .orElseGet(() -> {
                    Organizer newOrg = new Organizer();
                    newOrg.setUser(user);
                    return newOrg;
                });

        // Ensure business email is not taken by another organizer
        organizerRepository.findByBusinessEmailIgnoreCase(businessEmail)
                .ifPresent(existing -> {
                    if (!Objects.equals(existing.getId(), organizer.getId())) {
                        log.error("Business email already in use. email={}", businessEmail);
                        throw new OrganizerValidationException("Business email already exists.");
                    }
                });

        organizer.setUser(user);
        organizer.setBusinessName(request.getBusinessName());
        organizer.setBusinessEmail(businessEmail);
        organizer.setPhoneNum(request.getPhoneNum());
        if (request.getOrganizerType() != null) {
            organizer.setOrganizerType(request.getOrganizerType());
        }
        organizer.setPanNumber(request.getPanNumber());
        organizer.setWebsiteUrl(request.getWebsiteUrl());
        organizer.setAddress(request.getAddress());
        organizer.setCity(request.getCity());
        organizer.setCountry(request.getCountry());
        organizer.setProfileImageUrl(TEMP_PROFILE_IMAGE);

        Organizer savedOrganizer = organizerRepository.save(organizer);
        String objectName = imageStorageService.uploadOrganizerProfileImage(savedOrganizer.getId(), profileImage);
        savedOrganizer.setProfileImageUrl(objectName);
        log.info("Organizer profile created/updated with organizerId={}", savedOrganizer.getId());
        return organizerMapper.toDto(savedOrganizer);
    }

    @Override
    // Keeps the session open while the mapper reads the lazy user association;
    // open-in-view is off, so mapping outside a transaction throws.
    @Transactional
    @Cacheable(cacheNames = CacheConfig.ORGANIZER_LIST_CACHE, key = "#page + '-' + #size")
    public PageModel<OrganizerResponse> getAllOrganizers(int page, int size) {
        log.info("Fetching organizers with pagination. page={}, size={}", page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));

        Page<Organizer> organizerPage = organizerRepository.findAll(pageable);

        if (organizerPage.isEmpty()) {
            throw new OrganizerNotFoundException("No organizers found");
        }

        Page<OrganizerResponse> pageResult = organizerPage.map(organizerMapper::toDto);
        return PageModel.from(pageResult);
    }

    @Override
    // Same lazy-user mapping as getAllOrganizers — needs an open session.
    @Transactional
    @Cacheable(cacheNames = CacheConfig.ORGANIZER_BY_ID_CACHE, key = "#organizerId")
    public OrganizerResponse getOrganizerById(Long organizerId) {
        Organizer organizer = organizerRepository.findById(organizerId)
                .or(() -> organizerRepository.findByUser_Id(organizerId))
                .orElseThrow(() -> {
                    log.error("Organizer not found with organizerId or userId={}", organizerId);
                    return new OrganizerNotFoundException(organizerId);
                });
        return organizerMapper.toDto(organizer);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = CacheConfig.ORGANIZER_BY_ID_CACHE, key = "#organizerId"),
            evict = @CacheEvict(cacheNames = CacheConfig.ORGANIZER_LIST_CACHE, allEntries = true)
    )
    public OrganizerResponse updateOrganizerById(Long organizerId, UpdateOrganizerRequest request) {

        Organizer existingOrganizer = organizerRepository.findById(organizerId)
                .or(() -> organizerRepository.findByUser_Id(organizerId))
                .orElseThrow(() -> {
                    log.error("Organizer not found for update. organizerId={}", organizerId);
                    return new OrganizerNotFoundException(organizerId);
                });

        String normalizedEmail = null;
        if (request.getBusinessEmail() != null) {
            normalizedEmail = normalizeEmail(request.getBusinessEmail());
            String currentEmail = normalizeEmail(existingOrganizer.getBusinessEmail());
            if (!normalizedEmail.equalsIgnoreCase(currentEmail)
                    && organizerRepository.existsByBusinessEmailIgnoreCase(normalizedEmail)) {
                log.error("Business email already in use. email={}", normalizedEmail);
                throw new OrganizerValidationException("Business email already exists.");
            }
            request.setBusinessEmail(normalizedEmail);
        }

        boolean hasChanges = isChanged(request.getBusinessName(), existingOrganizer.getBusinessName())
                || (normalizedEmail != null && !normalizedEmail.equalsIgnoreCase(normalizeEmail(existingOrganizer.getBusinessEmail())))
                || isChanged(request.getPhoneNum(), existingOrganizer.getPhoneNum())
                || isChanged(request.getOrganizerType(), existingOrganizer.getOrganizerType())
                || isChanged(request.getPanNumber(), existingOrganizer.getPanNumber())
                || isChanged(request.getWebsiteUrl(), existingOrganizer.getWebsiteUrl())
                || isChanged(request.getAddress(), existingOrganizer.getAddress())
                || isChanged(request.getCity(), existingOrganizer.getCity())
                || isChanged(request.getCountry(), existingOrganizer.getCountry());

        if (!hasChanges) {
            log.warn("Update request contains no changes for organizerId={}", existingOrganizer.getId());
            throw new OrganizerValidationException("No changes detected. Please provide field with different data.");
        }

        organizerMapper.partialUpdateEntityFromDto(request, existingOrganizer);
        Organizer updatedOrganizer = organizerRepository.save(existingOrganizer);
        log.info("Organizer updated successfully. organizerId={}", organizerId);
        return organizerMapper.toDto(updatedOrganizer);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = CacheConfig.ORGANIZER_BY_ID_CACHE, key = "#organizerId"),
            evict = @CacheEvict(cacheNames = CacheConfig.ORGANIZER_LIST_CACHE, allEntries = true)
    )
    public OrganizerResponse updateUserStatus(Long organizerId, AdminOrganizerStatusRequest request) {
        Organizer organizer = organizerRepository.findById(organizerId)
                .orElseThrow(() -> {
                    log.error("Organizer not found for status update. organizerId={}", organizerId);
                    return new OrganizerNotFoundException(organizerId);
                });

        if (organizer.getOrganizerStatus() == request.getOrganizerStatus()) {
            throw new OrganizerValidationException("Organizer already has requested status.");
        }

        organizer.setOrganizerStatus(request.getOrganizerStatus());
        Organizer updatedOrganizer = organizerRepository.save(organizer);
        log.info("Organizer status updated by admin. organizerId={}, status={}", organizerId, request.getOrganizerStatus());
        return organizerMapper.toDto(updatedOrganizer);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.ORGANIZER_BY_ID_CACHE, key = "#id"),
            @CacheEvict(cacheNames = CacheConfig.ORGANIZER_LIST_CACHE, allEntries = true)
    })
    public String inactiveOrganizerById(Long id) {

        Organizer organizer = organizerRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Organizer not found, id = {}", id);
                    return new OrganizerNotFoundException(id);
                });
        organizer.setOrganizerStatus(OrganizerStatus.INACTIVE);
        organizerRepository.save(organizer);
        return "Organizer Inactivated Successfully";
    }

    private boolean isChanged(Object requestValue, Object currentValue) {
        return requestValue != null && !Objects.equals(requestValue, currentValue);
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            log.error("Business email cannot be null for organizer registration");
            throw new OrganizerValidationException("Business email cannot be null");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        log.debug("Email normalized from '{}' to '{}'", email, normalizedEmail);
        return normalizedEmail;
    }

}