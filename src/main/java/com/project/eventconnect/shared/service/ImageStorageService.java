package com.project.eventconnect.shared.service;

import org.springframework.web.multipart.MultipartFile;

public interface ImageStorageService {


    String uploadAttendeeProfileImage(Long attendeeProfileId, MultipartFile file);

    String uploadVenueImage(Long venueId, MultipartFile file);

    String uploadCategoryImage(Long categoryId, MultipartFile file);

    String uploadOrganizerProfileImage(Long organizerId, MultipartFile file);

    String uploadEventImage(Long eventId, MultipartFile file);

    String uploadEventBannerImage(Long eventId, MultipartFile file);


}

