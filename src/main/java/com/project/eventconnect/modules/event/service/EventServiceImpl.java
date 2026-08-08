package com.project.eventconnect.modules.event.service;

import com.project.eventconnect.config.cache_config.CacheConfig;
import com.project.eventconnect.modules.category.entity.Category;
import com.project.eventconnect.modules.category.exception.CategoryNotFoundException;
import com.project.eventconnect.modules.category.repository.CategoryRepository;
import com.project.eventconnect.modules.event.dto.request.EventRequestDto;
import com.project.eventconnect.modules.event.dto.request.UpdateEventRequest;
import com.project.eventconnect.modules.event.dto.response.EventResponseDto;
import com.project.eventconnect.modules.event.dto.request.EventSearchCriteria;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.event.repository.EventSpecifications;
import com.project.eventconnect.modules.event.enums.EventStatus;
import com.project.eventconnect.modules.event.exception.BadRequestException;
import com.project.eventconnect.modules.event.exception.EventNotFoundException;
import com.project.eventconnect.modules.event.mapper.EventMapper;
import com.project.eventconnect.modules.event.repository.EventRepository;
import com.project.eventconnect.modules.organizer_profile.entity.Organizer;
import com.project.eventconnect.modules.organizer_profile.exception.OrganizerNotFoundException;
import com.project.eventconnect.modules.organizer_profile.repository.OrganizerRepository;
import com.project.eventconnect.modules.venue.entity.Venue;
import com.project.eventconnect.modules.venue.exception.VenueNotFoundException;
import com.project.eventconnect.modules.venue.repository.VenueRepository;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class EventServiceImpl implements EventService {

    private static final String TEMP_EVENT_IMAGE = "pending";
    private static final String TEMP_EVENT_BANNER = "pending";

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;
    private final OrganizerRepository organizerRepository;
    private final CategoryRepository categoryRepository;
    private final VenueRepository venueRepository;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = CacheConfig.EVENT_BY_ID_CACHE, key = "#result.id"),
            evict = @CacheEvict(cacheNames = CacheConfig.EVENT_LIST_CACHE, allEntries = true)
    )
    public EventResponseDto createEvent(EventRequestDto dto, MultipartFile eventImage, MultipartFile bannerImage) {

        if (eventImage == null || eventImage.isEmpty()) {
            throw new BadRequestException("Event image is required");
        }

        if (bannerImage == null || bannerImage.isEmpty()) {
            throw new BadRequestException("Event banner image is required");
        }

        validateEventDates(dto);

        Organizer organizer = organizerRepository.findById(dto.getOrganizerId())
                .orElseThrow(() -> {
                    log.error("Organizer not found. id={}", dto.getOrganizerId());
                    return new OrganizerNotFoundException(dto.getOrganizerId());
                });


        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> {
                    log.error("Category not found. id={}", dto.getCategoryId());
                    return new CategoryNotFoundException(dto.getCategoryId());
                });

        Venue venue = venueRepository.findById(dto.getVenueId())
                .orElseThrow(() -> {
                    log.error("Venue not found. id={}", dto.getVenueId());
                    return new VenueNotFoundException(dto.getVenueId());
                });

        Event event = eventMapper.toEntity(dto);
        event.setOrganizer(organizer);
        event.setCategory(category);
        event.setVenue(venue);
        event.setEventImg(TEMP_EVENT_IMAGE);
        event.setBannerImageUrl(TEMP_EVENT_BANNER);

        Event savedEvent = eventRepository.save(event);
        String eventImageObject = imageStorageService.uploadEventImage(savedEvent.getId(), eventImage);
        String bannerImageObject = imageStorageService.uploadEventBannerImage(savedEvent.getId(), bannerImage);
        savedEvent.setEventImg(eventImageObject);
        savedEvent.setBannerImageUrl(bannerImageObject);

        log.info("Event created successfully. eventId={}, organizerId={}",
                savedEvent.getId(), dto.getOrganizerId());

        return eventMapper.toResponseDto(savedEvent);


    }

    @Override
    @Cacheable(cacheNames = CacheConfig.EVENT_BY_ID_CACHE, key = "#id")
    public EventResponseDto getActiveEventById(Long id) {
        Event event = eventRepository.findByIdAndStatusNot(id, EventStatus.CLOSED)
                .orElseThrow(() -> {
                    log.error("Active event not found with id: {}", id);
                    return new EventNotFoundException("Event not found, id: " + id);
                });
        log.info("Successfully fetched active event with id: {}", id);
        return eventMapper.toResponseDto(event);
    }

    @Override
    @Cacheable(
            cacheNames = CacheConfig.EVENT_LIST_CACHE,
            key = "#page + '-' + #size + '-' + (#sort ?: 'default')",
            // Filtered searches bypass the cache — the key above does not encode
            // the criteria, so caching them would serve narrowed results to
            // everyone asking for the plain catalogue.
            condition = "#criteria.isEmpty()"
    )
    public PageModel<EventResponseDto> getAllEvents(
            EventSearchCriteria criteria, String sort, int page, int size) {

        Pageable pageable = PageRequest.of(page, size, resolveSort(sort));
        Page<EventResponseDto> events = eventRepository
                .findAll(EventSpecifications.matching(criteria), pageable)
                .map(eventMapper::toResponseDto);
        log.info("Fetched {} events (total: {})", events.getNumberOfElements(), events.getTotalElements());
        return PageModel.from(events);
    }

    /** Whitelist — an unmapped value must not reach Sort.by() as a raw property name. */
    private Sort resolveSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by("createdAt").ascending();
        }
        return switch (sort) {
            case "soonest" -> Sort.by("startDateTime").ascending();
            case "latest" -> Sort.by("startDateTime").descending();
            case "price-asc" -> Sort.by("basePrice").ascending();
            case "price-desc" -> Sort.by("basePrice").descending();
            case "newest" -> Sort.by("createdAt").descending();
            default -> throw new BadRequestException("Unsupported sort value: " + sort);
        };
    }

    @Override
    // Without this the edited event keeps being served from the cached listing
    // and by-id entry until the TTL lapses, so the change looks like it was lost.
    @Caching(
            put = @CachePut(cacheNames = CacheConfig.EVENT_BY_ID_CACHE, key = "#result.id"),
            evict = @CacheEvict(cacheNames = CacheConfig.EVENT_LIST_CACHE, allEntries = true)
    )
    public EventResponseDto updateEventById(Long id, UpdateEventRequest dto) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Event not found for update with id: {}", id);
                    return new EventNotFoundException("Event not found with id: " + id);
                });

        validateEventOwnership(event);

        eventMapper.partialUpdateEntityFromDto(dto, event);
        Event updated = eventRepository.save(event);
        log.info("Event updated successfully with id: {}", updated.getId());
        return eventMapper.toResponseDto(updated);
    }

    @Override
    // A soft-deleted event must drop out of both caches, otherwise it keeps
    // appearing in the catalogue and stays reachable by id.
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.EVENT_BY_ID_CACHE, key = "#id"),
            @CacheEvict(cacheNames = CacheConfig.EVENT_LIST_CACHE, allEntries = true)
    })
    public String deleteEvent(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Event not found for deletion with id: {}", id);
                    return new EventNotFoundException("Event not found with id: " + id);
                });

        validateEventOwnership(event);

        event.setStatus(EventStatus.CLOSED);
        eventRepository.save(event);
        log.info("Event with id: {} marked as CLOSED (soft deleted)", id);
        return "Event deleted successfully";
    }

    private void validateEventOwnership(Event event) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }

        String currentUsername = auth.getName();
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));

        if (isAdmin) {
            return; // Admin can manage any event
        }

        if (event.getOrganizer() == null
                || event.getOrganizer().getUser() == null
                || !currentUsername.equalsIgnoreCase(event.getOrganizer().getUser().getEmail())) {
            log.warn("Unauthorized attempt to modify eventId={} by user={}", event.getId(), currentUsername);
            throw new AccessDeniedException("You are only authorized to edit or delete your own events.");
        }
    }

    private void validateEventDates(EventRequestDto dto) {
        log.debug("Validating event dates — start: {}, end: {}", dto.getStartDateTime(), dto.getEndDateTime());
        if (dto.getStartDateTime() != null && dto.getEndDateTime() != null && dto.getEndDateTime().isBefore(dto.getStartDateTime())) {
            log.error("Invalid event dates — end: {} is before start: {}", dto.getEndDateTime(), dto.getStartDateTime());
            throw new IllegalArgumentException("End time must be after start time");
        }

    }
}