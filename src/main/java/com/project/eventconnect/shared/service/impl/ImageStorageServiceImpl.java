package com.project.eventconnect.shared.service.impl;

import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.attendee_profile.exception.AttendeeProfileNotFoundException;
import com.project.eventconnect.modules.attendee_profile.repository.AttendeeProfileRepository;
import com.project.eventconnect.modules.category.entity.Category;
import com.project.eventconnect.modules.category.exception.CategoryNotFoundException;
import com.project.eventconnect.modules.category.repository.CategoryRepository;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.event.exception.EventNotFoundException;
import com.project.eventconnect.modules.event.repository.EventRepository;
import com.project.eventconnect.modules.organizer_profile.entity.Organizer;
import com.project.eventconnect.modules.organizer_profile.exception.OrganizerNotFoundException;
import com.project.eventconnect.modules.organizer_profile.repository.OrganizerRepository;
import com.project.eventconnect.modules.venue.entity.Venue;
import com.project.eventconnect.modules.venue.exception.VenueNotFoundException;
import com.project.eventconnect.modules.venue.repository.VenueRepository;
import com.project.eventconnect.shared.service.FileStoragePort;
import com.project.eventconnect.shared.service.ImageStorageService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional

public class ImageStorageServiceImpl implements ImageStorageService {

    private final FileStoragePort fileStoragePort;
    private final AttendeeProfileRepository attendeeProfileRepository;
    private final VenueRepository venueRepository;
    private final OrganizerRepository organizerRepository;
    private final CategoryRepository categoryRepository;
    private final EventRepository eventRepository;

    @Override
    public String uploadAttendeeProfileImage(Long attendeeProfileId, MultipartFile file) {
        AttendeeProfile attendeeProfile = attendeeProfileRepository.findById(attendeeProfileId)
                .orElseThrow(() -> {
                    log.error("Attendee profile not found for image upload. attendeeProfileId={}", attendeeProfileId);
                    return new AttendeeProfileNotFoundException("Attendee profile not found with id: " + attendeeProfileId);
                });

        String objectName = storeImage(file, "attendees/" + attendeeProfileId + "/profile");
        attendeeProfile.setProfileImageUrl(objectName);
        attendeeProfileRepository.save(attendeeProfile);
        log.info("Attendee profile image uploaded. attendeeProfileId={}, objectName={}", attendeeProfileId, objectName);
        return objectName;
    }

    @Override
    public String uploadCategoryImage(Long categoryId, MultipartFile file) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> {
                    log.error("Category not found for image upload. categoryId={}", categoryId);
                    return new CategoryNotFoundException(categoryId);
                });

        String objectName = storeImage(file, "categories/" + categoryId + "/image");
        category.setCategoryImg(objectName);
        categoryRepository.save(category);
        log.info("Category image uploaded. categoryId={}, objectName={}", categoryId, objectName);
        return objectName;
    }

    @Override
    public String uploadVenueImage(Long venueId, MultipartFile file) {
        Venue venue = venueRepository.findById(venueId)
                .orElseThrow(() -> {
                    log.error("Venue not found for image upload. venueId={}", venueId);
                    return new VenueNotFoundException(venueId);
                });

        String objectName = storeImage(file, "venues/" + venueId + "/image");
        venue.setVenueImg(objectName);
        venueRepository.save(venue);
        log.info("Venue image uploaded. venueId={}, objectName={}", venueId, objectName);
        return objectName;
    }

    @Override
    public String uploadOrganizerProfileImage(Long organizerId, MultipartFile file) {
        Organizer organizer = organizerRepository.findById(organizerId)
                .orElseThrow(() -> {
                    log.error("Organizer not found for image upload. organizerId={}", organizerId);
                    return new OrganizerNotFoundException(organizerId);
                });

        String objectName = storeImage(file, "organizers/" + organizerId + "/profile");
        organizer.setProfileImageUrl(objectName);
        organizerRepository.save(organizer);
        log.info("Organizer profile image uploaded. organizerId={}, objectName={}", organizerId, objectName);
        return objectName;
    }

    @Override
    public String uploadEventImage(Long eventId, MultipartFile file) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> {
                    log.error("Event not found for image upload. eventId={}", eventId);
                    return new EventNotFoundException(" with id: " + eventId);
                });

        String objectName = storeImage(file, "events/" + eventId + "/event");
        event.setEventImg(objectName);
        eventRepository.save(event);
        log.info("Event image uploaded. eventId={}, objectName={}", eventId, objectName);
        return objectName;
    }

    @Override
    public String uploadEventBannerImage(Long eventId, MultipartFile file) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> {
                    log.error("Event not found for banner upload. eventId={}", eventId);
                    return new EventNotFoundException(" with id: " + eventId);
                });

        String objectName = storeImage(file, "events/" + eventId + "/banner");
        event.setBannerImageUrl(objectName);
        eventRepository.save(event);
        log.info("Event banner uploaded. eventId={}, objectName={}", eventId, objectName);
        return objectName;
    }

    private String storeImage(MultipartFile file, String prefix) {
        validateImageFile(file);
        String objectName = buildObjectName(prefix, file);
        return fileStoragePort.uploadFile(objectName, file);
    }

    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }
        String contentType = file.getContentType();
        boolean isImage = false;
        if (contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            isImage = true;
        } else {
            // Fallback check on file extension for clients that send generic content types (e.g. application/octet-stream)
            String filename = file.getOriginalFilename();
            if (filename != null) {
                String lower = filename.toLowerCase(Locale.ROOT);
                if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                        || lower.endsWith(".gif") || lower.endsWith(".webp") || lower.endsWith(".bmp")) {
                    isImage = true;
                }
            }
        }
        if (!isImage) {
            throw new IllegalArgumentException("Only image files are allowed. Got content-type: " + contentType);
        }
    }

    private String buildObjectName(String prefix, MultipartFile file) {
        String originalName = file.getOriginalFilename();
        String safeName = (originalName == null || originalName.isBlank())
                ? "image"
                : originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return prefix + "/" + UUID.randomUUID() + "-" + safeName;
    }
}

