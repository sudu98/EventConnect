package com.project.eventconnect.modules.venue.service;


import com.project.eventconnect.modules.venue.dto.request.UpdateVenueRequest;
import com.project.eventconnect.modules.venue.dto.request.VenueRequest;
import com.project.eventconnect.modules.venue.dto.response.VenueResponse;
import com.project.eventconnect.modules.venue.entity.Venue;
import com.project.eventconnect.modules.venue.exception.VenueAlreadyExistsException;
import com.project.eventconnect.modules.venue.exception.VenueNotFoundException;
import com.project.eventconnect.modules.venue.exception.VenueValidationException;
import com.project.eventconnect.modules.venue.mapper.VenueMapper;
import com.project.eventconnect.modules.venue.repository.VenueRepository;
import com.project.eventconnect.shared.resource.PageModel;
import com.project.eventconnect.shared.service.ImageStorageService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Objects;

@Service
@Slf4j
@RequiredArgsConstructor
public class VenueServiceImpl implements VenueService {

    private static final String TEMP_VENUE_IMAGE = "pending";

    private final VenueRepository venueRepository;
    private final VenueMapper venueMapper;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional
    public VenueResponse createVenue(VenueRequest request, MultipartFile imageFile) {
        if (imageFile == null || imageFile.isEmpty()) {
            throw new VenueValidationException("Venue image is required");
        }

        String normalizedName = request.getName().trim();
        String normalizedAddress = request.getAddress().trim();
        String normalizedCity = request.getCity().trim();

        if (venueRepository.existsByNameIgnoreCaseAndAddressIgnoreCaseAndCityIgnoreCase(
                normalizedName, normalizedAddress, normalizedCity)) {
            log.error("Venue already exits, name = {}, address = {} ", request.getName(), request.getAddress());
            throw new VenueAlreadyExistsException(normalizedName, normalizedAddress, normalizedCity);
        }

        Venue venue = venueMapper.toEntity(request);
        venue.setName(normalizedName);
        venue.setAddress(normalizedAddress);
        venue.setCity(normalizedCity);
        venue.setState(request.getState().trim());
        venue.setCountry(request.getCountry().trim());
        venue.setPostalCode(request.getPostalCode().trim());
        venue.setVenueImg(TEMP_VENUE_IMAGE);

        Venue savedVenue = venueRepository.save(venue);
        String objectName = imageStorageService.uploadVenueImage(savedVenue.getId(), imageFile);
        savedVenue.setVenueImg(objectName);
        log.info("Venue created with venueId={}", savedVenue.getId());

        return venueMapper.toDto(savedVenue);
    }

    @Override
    public PageModel<VenueResponse> getAllVenues(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));
        Page<Venue> venuePage = venueRepository.findAll(pageable);
        Page<VenueResponse> pageResult = venuePage.map(venueMapper::toDto);
        return PageModel.from(pageResult);
    }

    @Override
    public VenueResponse getVenueById(Long venueId) {
        Venue venue = venueRepository.findById(venueId)
                .orElseThrow(() ->
                {
                    log.error("Venues not found. id = {}", venueId);
                    return new VenueNotFoundException(venueId);
                });
        return venueMapper.toDto(venue);
    }

    @Override
    @Transactional
    public VenueResponse updateVenueById(Long venueId, UpdateVenueRequest request) {
        Venue existingVenue = venueRepository.findById(venueId)
                .orElseThrow(() ->
                {
                    log.error("Venue not found. id = {}", venueId);
                    return new VenueNotFoundException(venueId);
                });

        String nextName = request.getName() != null ? request.getName().trim() : existingVenue.getName();
        String nextAddress = request.getAddress() != null ? request.getAddress().trim() : existingVenue.getAddress();
        String nextCity = request.getCity() != null ? request.getCity().trim() : existingVenue.getCity();

        validateHasChanges(existingVenue, request, nextName, nextAddress, nextCity);

        boolean identityChanged = !existingVenue.getName().equalsIgnoreCase(nextName)
                || !existingVenue.getAddress().equalsIgnoreCase(nextAddress)
                || !existingVenue.getCity().equalsIgnoreCase(nextCity);

        if (identityChanged && venueRepository.existsByNameIgnoreCaseAndAddressIgnoreCaseAndCityIgnoreCase(
                nextName, nextAddress, nextCity)) {
            throw new VenueAlreadyExistsException(nextName, nextAddress, nextCity);
        }

        venueMapper.partialUpdateEntityFromDto(request, existingVenue);
        existingVenue.setName(nextName);
        existingVenue.setAddress(nextAddress);
        existingVenue.setCity(nextCity);

        if (request.getState() != null) {
            existingVenue.setState(request.getState().trim());
        }

        if (request.getCountry() != null) {
            existingVenue.setCountry(request.getCountry().trim());
        }

        if (request.getPostalCode() != null) {
            existingVenue.setPostalCode(request.getPostalCode().trim());
        }

        Venue updatedVenue = venueRepository.save(existingVenue);
        return venueMapper.toDto(updatedVenue);
    }

    @Override
    @Transactional
    public void deleteVenueById(Long venueId) {
        Venue venue = venueRepository.findById(venueId)
                .orElseThrow(() -> {
                    log.error("Venue not found. id = {}", venueId);
                    return new VenueNotFoundException(venueId);
                });
        venueRepository.delete(venue);
    }

    private void validateHasChanges(
            Venue existingVenue,
            UpdateVenueRequest request,
            String nextName,
            String nextAddress,
            String nextCity) {

        boolean hasChanges = false;

        if (!existingVenue.getName().equals(nextName)) {
            hasChanges = true;
        }

        if (!existingVenue.getAddress().equals(nextAddress)) {
            hasChanges = true;
        }

        if (!existingVenue.getCity().equals(nextCity)) {
            hasChanges = true;
        }

        if (request.getState() != null && !Objects.equals(request.getState().trim(), existingVenue.getState())) {
            hasChanges = true;
        }

        if (request.getCountry() != null && !Objects.equals(request.getCountry().trim(), existingVenue.getCountry())) {
            hasChanges = true;
        }

        if (request.getPostalCode() != null && !Objects.equals(request.getPostalCode().trim(), existingVenue.getPostalCode())) {
            hasChanges = true;
        }

        if (request.getCapacity() != null && !Objects.equals(request.getCapacity(), existingVenue.getCapacity())) {
            hasChanges = true;
        }

        if (!hasChanges) {
            log.error("There is no changes to update");
            throw new VenueValidationException("No changes detected. Please provide field with different data.");
        }
    }
}