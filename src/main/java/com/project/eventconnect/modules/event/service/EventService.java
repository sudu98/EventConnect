package com.project.eventconnect.modules.event.service;

import com.project.eventconnect.modules.event.dto.request.EventRequestDto;
import com.project.eventconnect.modules.event.dto.request.EventSearchCriteria;
import com.project.eventconnect.modules.event.dto.request.UpdateEventRequest;
import com.project.eventconnect.modules.event.dto.response.EventResponseDto;
import com.project.eventconnect.shared.resource.PageModel;
import org.springframework.web.multipart.MultipartFile;

public interface EventService {

  EventResponseDto createEvent(EventRequestDto dto, MultipartFile eventImage, MultipartFile bannerImage);

  EventResponseDto getActiveEventById(Long id);

  PageModel<EventResponseDto> getAllEvents(EventSearchCriteria criteria, String sort, int page, int size);

  EventResponseDto updateEventById(Long id, UpdateEventRequest dto);

  String deleteEvent(Long id);




}