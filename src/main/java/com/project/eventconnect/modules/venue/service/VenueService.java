package com.project.eventconnect.modules.venue.service;

import com.project.eventconnect.modules.venue.dto.request.UpdateVenueRequest;
import com.project.eventconnect.modules.venue.dto.request.VenueRequest;
import com.project.eventconnect.modules.venue.dto.response.VenueResponse;
import com.project.eventconnect.shared.resource.PageModel;
import org.springframework.web.multipart.MultipartFile;

public interface VenueService {

    VenueResponse createVenue(VenueRequest request, MultipartFile imageFile);

    PageModel<VenueResponse> getAllVenues(int page, int size);

    VenueResponse getVenueById(Long venueId);

    VenueResponse updateVenueById(Long venueId, UpdateVenueRequest request);

    void deleteVenueById(Long venueId);
}
