package com.project.eventconnect.modules.booking.service;


import com.project.eventconnect.config.cache_config.CacheConfig;
import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.attendee_profile.exception.AttendeeProfileNotFoundException;
import com.project.eventconnect.modules.attendee_profile.repository.AttendeeProfileRepository;
import com.project.eventconnect.modules.booking.dto.request.BookingCancelRequest;
import com.project.eventconnect.modules.booking.dto.request.BookingCreateRequest;
import com.project.eventconnect.modules.booking.dto.response.BookingResponse;
import com.project.eventconnect.modules.booking.entity.Booking;
import com.project.eventconnect.modules.booking.entity.BookingItem;
import com.project.eventconnect.modules.booking.enums.BookingStatus;
import com.project.eventconnect.modules.booking.enums.CancellationSource;
import com.project.eventconnect.modules.booking.exception.BookingNotFoundException;
import com.project.eventconnect.modules.booking.exception.BookingValidationException;
import com.project.eventconnect.modules.booking.exception.InvalidBookingStateException;
import com.project.eventconnect.modules.booking.mapper.BookingMapper;
import com.project.eventconnect.modules.booking.repository.BookingItemRepository;
import com.project.eventconnect.modules.booking.repository.BookingRepository;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.event.enums.EventStatus;
import com.project.eventconnect.modules.event.exception.EventNotFoundException;
import com.project.eventconnect.modules.event.repository.EventRepository;
import com.project.eventconnect.modules.notification.service.WebSocketNotificationService;
import com.project.eventconnect.modules.ticket.dto.request.TicketRequestDto;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.modules.ticket.entity.Ticket;
import com.project.eventconnect.modules.ticket.enums.TicketStatus;
import com.project.eventconnect.modules.ticket.repository.TicketRepository;
import com.project.eventconnect.modules.ticket.service.TicketService;
import com.project.eventconnect.shared.resource.PageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final BookingItemRepository bookingItemRepository;
    private final EventRepository eventRepository;
    private final AttendeeProfileRepository attendeeProfileRepository;
    private final BookingMapper bookingMapper;
    private final TicketService ticketService;
    private final TicketRepository ticketRepository;
    private final WebSocketNotificationService webSocketNotificationService;

    @Value("${app.booking.vat-rate}")
    private BigDecimal vatRate;

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = CacheConfig.BOOKING_BY_ID_CACHE, key = "#result.id"),
            evict = @CacheEvict(cacheNames = CacheConfig.BOOKING_LIST_CACHE, allEntries = true)
    )
    public BookingResponse createBooking(BookingCreateRequest request) {
        Long eventId = request.getEventId();
        Long attendeeId = request.getAttendeeId();

        log.info("Creating booking for eventId: {} and attendeeId: {}", eventId, attendeeId);

        Event event = getEventOrThrow(eventId);
        AttendeeProfile attendeeProfile = getAttendeeOrThrow(attendeeId);

        validateBookingRequest(eventId, request.getQuantity());

        BigDecimal unitPrice = event.getBasePrice();
        BigDecimal subtotalAmount = unitPrice.multiply(BigDecimal.valueOf(request.getQuantity()));
        BigDecimal taxAmount = subtotalAmount.multiply(vatRate);
        BigDecimal totalAmount = subtotalAmount.add(taxAmount);

        Booking booking = new Booking();
        booking.setBookingCode(generateBookingCode());
        booking.setEvent(event);
        booking.setAttendee(attendeeProfile);
        booking.setBookingStatus(BookingStatus.REQUESTED);
        booking.setTotalTickets(request.getQuantity());
        booking.setSubtotalAmount(subtotalAmount);
        booking.setTaxAmount(taxAmount);
        booking.setTotalAmount(totalAmount);
        booking.setCurrency(request.getCurrency());
        booking.setBookedAt(LocalDateTime.now());

        Booking savedBooking = bookingRepository.save(booking);

        BookingItem bookingItem = new BookingItem();
        bookingItem.setBooking(savedBooking);
        bookingItem.setUnitPrice(unitPrice);
        bookingItem.setQuantity(request.getQuantity());
        bookingItem.setLineTotal(subtotalAmount);

        bookingItemRepository.save(bookingItem);


        return bookingMapper.toResponse(
                savedBooking,
                bookingItemRepository.findByBooking_Id(savedBooking.getId()),
                ticketRepository.findByBooking_Id(savedBooking.getId())
        );
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "booking.by.id", key = "#id", unless = "#result == null")
    public BookingResponse getBookingById(Long id) {
        Booking booking = findBookingByIdOrThrow(id);
        log.info("Booking fetched successfully with id: {}", id);

        return bookingMapper.toResponse(
                booking,
                bookingItemRepository.findByBooking_Id(booking.getId()),
                ticketRepository.findByBooking_Id(booking.getId())
        );
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(
            cacheNames = "booking.list",
            key = "'page=' + #page + ':size=' + #size",
            unless = "#result == null"
    )
    public PageModel<BookingResponse> getBookings(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));

        Page<BookingResponse> result = bookingRepository.findAllWithItems(pageable)
                .map(booking -> bookingMapper.toResponse(
                        booking,
                        bookingItemRepository.findByBooking_Id(booking.getId()),
                        ticketRepository.findByBooking_Id(booking.getId())
                ));

        log.info("Bookings fetched successfully. Total elements: {}", result.getTotalElements());

        return PageModel.from(result);
    }

    @Override
    @Transactional
    @Caching(
            put = {
                    @CachePut(cacheNames = "booking.by.id", key = "#id", unless = "#result == null")
            },
            evict = {
                    @CacheEvict(cacheNames = "booking.list", allEntries = true)
            }
    )
    public BookingResponse cancelBooking(Long id, BookingCancelRequest request) {
        Booking booking = findBookingByIdOrThrow(id);

        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            log.error("Booking is already cancelled with id: {}", id);
            throw new InvalidBookingStateException("Booking is already cancelled");
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        booking.setCancelReason(request.getCancelReason());
        booking.setCancellationSource(CancellationSource.ATTENDEE);

        Booking updatedBooking = bookingRepository.save(booking);

        return bookingMapper.toResponse(
                updatedBooking,
                bookingItemRepository.findByBooking_Id(updatedBooking.getId()),
                ticketRepository.findByBooking_Id(updatedBooking.getId())
        );
    }

    @Override
    @Transactional
    @Caching(
            put = {
                    @CachePut(cacheNames = "booking.by.id", key = "#id", unless = "#result == null")
            },
            evict = {
                    @CacheEvict(cacheNames = "booking.list", allEntries = true),
                    // Voiding tickets below invalidates every ticket projection.
                    @CacheEvict(cacheNames = CacheConfig.TICKET_BY_ATTENDEE_CACHE, allEntries = true),
                    @CacheEvict(cacheNames = CacheConfig.TICKET_BY_EVENT_CACHE, allEntries = true),
                    @CacheEvict(cacheNames = CacheConfig.TICKET_BY_NUMBER_CACHE, allEntries = true)
            }
    )
    public BookingResponse adminCancelBooking(Long id, BookingCancelRequest request) {
        Booking booking = findBookingByIdOrThrow(id);

        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            log.error("Admin cancel failed. Booking already cancelled with id: {}", id);
            throw new InvalidBookingStateException("Booking is already cancelled");
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        booking.setCancelReason(request.getCancelReason());
        booking.setCancellationSource(CancellationSource.ADMIN);

        Booking updatedBooking = bookingRepository.save(booking);

        int voided = voidOutstandingTickets(updatedBooking);
        notifyAttendeeOfCancellation(updatedBooking, voided);

        log.info("Admin cancelled bookingId={} and voided {} ticket(s)", id, voided);

        return bookingMapper.toResponse(
                updatedBooking,
                bookingItemRepository.findByBooking_Id(updatedBooking.getId()),
                ticketRepository.findByBooking_Id(updatedBooking.getId())
        );
    }

    /**
     * Cancels tickets that can still be used. CHECKED_IN is left untouched —
     * that attendance already happened and rewriting it would lose the record.
     */
    private int voidOutstandingTickets(Booking booking) {
        int voided = 0;
        for (Ticket ticket : ticketRepository.findByBooking_Id(booking.getId())) {
            if (ticket.getStatus() == TicketStatus.CHECKED_IN
                    || ticket.getStatus() == TicketStatus.CANCELLED) {
                continue;
            }
            ticket.setStatus(TicketStatus.CANCELLED);
            ticketRepository.save(ticket);
            voided++;
        }
        return voided;
    }

    private void notifyAttendeeOfCancellation(Booking booking, int voidedTickets) {
        String message = "An administrator cancelled your booking for "
                + booking.getEvent().getTitle()
                + (voidedTickets > 0
                ? " — " + voidedTickets + " ticket(s) are no longer valid."
                : ".");
        try {
            webSocketNotificationService.sendNotification(
                    booking.getAttendee().getUser().getId(), message);
        } catch (Exception ex) {
            // A failed push must not roll back a completed cancellation.
            log.error("Failed to notify attendee of cancellation for bookingId={}",
                    booking.getId(), ex);
        }
    }

    @Override
    public TicketResponseDto generateTicket(Long id) {
        Booking booking = findBookingByIdOrThrow(id);

        if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            log.error("Ticket generation failed. Booking must be CONFIRMED. bookingId={}, status={}", id, booking.getBookingStatus());
            throw new InvalidBookingStateException("Ticket can only be generated for confirmed bookings");
        }

        TicketRequestDto ticketRequest = TicketRequestDto.builder()
                .bookingId(booking.getId())
                .eventId(booking.getEvent().getId())
                .attendeeId(booking.getAttendee().getId())
                .build();

        log.info("Generating ticket for bookingId={}", id);

        return ticketService.issueTicket(ticketRequest);
    }

    private Booking findBookingByIdOrThrow(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Booking not found with id: {}", id);
                    return new BookingNotFoundException("Booking not found with id: " + id);
                });
    }

    private Event getEventOrThrow(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> {
                    log.error("Event not found with id: {}", eventId);
                    return new BookingValidationException("Event not found with id: " + eventId);
                });
    }

    private AttendeeProfile getAttendeeOrThrow(Long attendeeId) {
        return attendeeProfileRepository.findById(attendeeId)
                .orElseThrow(() -> {
                    log.error("Attendee profile not found with id: {}", attendeeId);
                    return new AttendeeProfileNotFoundException("Attendee profile not found with id: " + attendeeId);
                });
    }

    private void validateBookingRequest(Long id, Integer quantity) {

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Event not found for booking with id: {}", id);
                    return new EventNotFoundException("Event not found with id: " + id);
                });

        if (event.getStatus() != EventStatus.UPCOMING) {
            log.error("Booking is only allowed for upcoming events. Event id: {}", event.getId());
            throw new BookingValidationException("Booking is only allowed for upcoming events");
        }

        if (quantity == null || quantity <= 0) {
            log.error("Invalid booking quantity: {}", quantity);
            throw new BookingValidationException("Quantity must be greater than 0");
        }

        if (event.getTicketLimit() == null || event.getTicketLimit() <= 0) {
            log.error("Invalid ticket limit for event id: {}", event.getId());
            throw new BookingValidationException("Event ticket limit is not valid");
        }

        if (quantity > event.getTicketLimit()) {
            log.error("Requested quantity exceeds ticket limit for event id: {}", event.getId());
            throw new BookingValidationException("Requested quantity exceeds event ticket limit");
        }

        if (event.getBasePrice() == null || event.getBasePrice().compareTo(BigDecimal.ZERO) < 0) {
            log.error("Invalid base price for event id: {}", event.getId());
            throw new BookingValidationException("Event base price is not valid");
        }

    }
    private String generateBookingCode() {
        return "BOOK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}