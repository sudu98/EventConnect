package com.project.eventconnect.modules.venue.controller;


import com.project.eventconnect.modules.venue.dto.request.UpdateVenueRequest;
import com.project.eventconnect.modules.venue.dto.request.VenueRequest;
import com.project.eventconnect.modules.venue.dto.response.VenueResponse;
import com.project.eventconnect.modules.venue.service.VenueService;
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
@RequestMapping("/api/v1/venue")
public class VenueController {

    private final VenueService venueService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<VenueResponse> createVenue(
            @Valid @RequestPart("data") VenueRequest request,
            @RequestPart("imageFile") MultipartFile imageFile
    ) {
        VenueResponse response = venueService.createVenue(request, imageFile);
        return ApiResponse.success(response);
    }

    @GetMapping("/get-all")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<VenueResponse>> getAllVenues(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.success(venueService.getAllVenues(page, size));
    }

    @GetMapping("/venues/{venueId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<VenueResponse> getVenueById(@PathVariable Long venueId) {
        return ApiResponse.success(venueService.getVenueById(venueId));
    }

    @PutMapping("/venues/{venueId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<VenueResponse> updateVenueById(
            @PathVariable Long venueId,
            @RequestBody @Valid UpdateVenueRequest request) {
        return ApiResponse.success(venueService.updateVenueById(venueId, request));
    }

    @DeleteMapping("/venues/{venueId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> deleteVenueById(@PathVariable Long venueId) {
        venueService.deleteVenueById(venueId);
        return ApiResponse.success(null);
    }
}