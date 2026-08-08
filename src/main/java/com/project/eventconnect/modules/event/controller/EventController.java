package com.project.eventconnect.modules.event.controller;


import com.project.eventconnect.modules.event.dto.request.EventRequestDto;
import com.project.eventconnect.modules.event.dto.request.EventSearchCriteria;
import com.project.eventconnect.modules.event.dto.request.UpdateEventRequest;
import com.project.eventconnect.modules.event.dto.response.EventResponseDto;
import com.project.eventconnect.modules.event.enums.EventStatus;
import com.project.eventconnect.modules.event.service.EventService;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventService eventService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<EventResponseDto> createEvent(
            @Valid @RequestPart("data") EventRequestDto dto,
            @RequestPart("eventImage") MultipartFile eventImage,
            @RequestPart("bannerImage") MultipartFile bannerImage
    ) {
        EventResponseDto response = eventService.createEvent(dto, eventImage, bannerImage);
        return ApiResponse.success(response);
    }
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<EventResponseDto> getEvent(@PathVariable Long id) {
        return ApiResponse.success(eventService.getActiveEventById(id));
    }

    /**
     * Public catalogue. Every filter is optional — omitting them all returns the
     * same listing this endpoint has always returned.
     */
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<EventResponseDto>> getAllEvents(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long venueId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            /** soonest | latest | price-asc | price-desc | newest. Omit for insertion order. */
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int size) {

        EventSearchCriteria criteria = new EventSearchCriteria(
                search, categoryId, venueId, city, status, minPrice, maxPrice, from, to);
        return ApiResponse.success(eventService.getAllEvents(criteria, sort, page, size));
    }


    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<EventResponseDto> updateEvent(
            @PathVariable Long id,
            @RequestBody @Valid UpdateEventRequest dto) {
        return ApiResponse.success(eventService.updateEventById(id, dto));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ApiResponse<String> deleteEvent(@PathVariable Long id) {
        return ApiResponse.success(eventService.deleteEvent(id));
    }
}