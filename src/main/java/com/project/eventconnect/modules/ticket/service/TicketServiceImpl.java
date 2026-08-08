package com.project.eventconnect.modules.ticket.service;


import com.project.eventconnect.config.cache_config.CacheConfig;
import com.project.eventconnect.modules.booking.entity.Booking;
import com.project.eventconnect.modules.booking.repository.BookingRepository;
import com.project.eventconnect.modules.event.entity.Event;
import com.project.eventconnect.modules.payment.entity.Payment;
import com.project.eventconnect.modules.payment.repository.PaymentRepository;
import com.project.eventconnect.modules.ticket.dto.request.TicketRequestDto;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.modules.ticket.entity.Ticket;
import com.project.eventconnect.modules.ticket.enums.TicketStatus;
import com.project.eventconnect.modules.ticket.exception.TicketAlreadyUsedException;
import com.project.eventconnect.modules.ticket.exception.TicketNotFoundException;
import com.project.eventconnect.modules.ticket.exception.TicketNotValidException;
import com.project.eventconnect.modules.ticket.mapper.TicketMapper;
import com.project.eventconnect.modules.ticket.repository.TicketRepository;
import com.project.eventconnect.shared.pdf.TicketPdfService;
import com.project.eventconnect.shared.qrcode.QrCodeService;
import com.project.eventconnect.shared.qrcode.TicketQrPayload;
import com.project.eventconnect.shared.resource.PageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final TicketMapper ticketMapper;
    private final QrCodeService qrCodeService;
    private final TicketPdfService ticketPdfService;

    @Override
    public byte[] generateTicketPdf(String ticketNumber) {

        log.info("Generating PDF for ticketNumber={}", ticketNumber);

        Ticket ticket = ticketRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> {
                    log.error("PDF generation failed. Ticket not found. ticketNumber={}", ticketNumber);
                    return new TicketNotFoundException("Ticket Not Found: " + ticketNumber);
                });

        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new TicketNotValidException("Cancelled tickets cannot be downloaded");
        }

        // Lazy association — safe here because the class is @Transactional(readOnly = true).
        Event event = ticket.getBooking().getEvent();

        byte[] qr = qrCodeService.generateQrCode(qrPayloadFor(ticket, event));

        return ticketPdfService.generateTicketPdf(
                event.getTitle(),
                event.getBasePrice(),
                event.getStartDateTime(),
                event.getEndDateTime(),
                qr,
                ticket.getTicketNumber());
    }
    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.TICKET_BY_ATTENDEE_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.TICKET_BY_EVENT_CACHE, allEntries = true)
    })
    public TicketResponseDto issueTicket(TicketRequestDto dto) {

        Ticket ticket = ticketMapper.toEntity(dto);
        Booking booking = bookingRepository.findById(dto.getBookingId())
                .orElseThrow(() -> new TicketNotValidException("Booking not found with id: " + dto.getBookingId()));
        ticket.setBooking(booking);

        // Set payment if paymentId is provided
        if (dto.getPaymentId() != null) {
            Payment payment = paymentRepository.findById(dto.getPaymentId())
                    .orElseThrow(() -> new TicketNotValidException("Payment not found with id: " + dto.getPaymentId()));
            ticket.setPayment(payment);
        }

        String ticketNumber = generateTicketNumber();
        ticket.setTicketNumber(ticketNumber);
        // Was a random UUID that nothing ever read — the column claimed to hold
        // the QR payload while the QR actually encoded the bare ticket number.
        // Now it holds the real payload, so the PDF and the in-app QR both
        // render the same thing from one source.
        ticket.setQrCodeData(TicketQrPayload.build(
                booking.getEvent() == null ? null : booking.getEvent().getTitle(),
                booking.getEvent() == null ? null : booking.getEvent().getStartDateTime(),
                ticketNumber));
        ticket.setStatus(TicketStatus.ISSUED);
        ticket.setIssuedAt(LocalDateTime.now());

        Ticket saved = ticketRepository.save(ticket);

        log.info("Ticket issued successfully. ticketNumber={}, attendeeId={}, eventId={}",
                saved.getTicketNumber(), saved.getAttendeeId(), saved.getEventId());

        return ticketMapper.toResponseDto(saved);
    }

    @Override
    @Cacheable(
            cacheNames = CacheConfig.TICKET_BY_NUMBER_CACHE,
            key = "#ticketNumber"
    )
    public TicketResponseDto getTicketsByTicketNumber(String ticketNumber) {

        log.info("Fetching ticket by ticketNumber={}", ticketNumber);

        Ticket ticket = ticketRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> {
                    log.error("Ticket fetch failed. Ticket not found. ticketNumber={}", ticketNumber);
                    return new TicketNotFoundException("Ticket Not Found: " + ticketNumber);
                });

        return ticketMapper.toResponseDto(ticket);
    }

    @Override
    @Cacheable(
            cacheNames = CacheConfig.TICKET_BY_ATTENDEE_CACHE,
            key = "#attendeeId + '-' + #page + '-' + #size"
    )
    public PageModel<TicketResponseDto> getTicketsByAttendee(Long attendeeId, int page, int size) {

        log.info("Fetching tickets by attendeeId={}, page={}, size={}",
                attendeeId, page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").ascending());

        Page<TicketResponseDto> result = ticketRepository
                .findByAttendeeId(attendeeId, pageable)
                .map(ticketMapper::toResponseDto);

        return PageModel.from(result);
    }

    @Override
    @Cacheable(
            cacheNames = CacheConfig.TICKET_BY_EVENT_CACHE,
            key = "#eventId + '-' + #page + '-' + #size"
    )
    public PageModel<TicketResponseDto> getTicketsByEvent(Long eventId, int page, int size) {

        log.info("Fetching tickets by eventId={}, page={}, size={}",
                eventId, page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").ascending());

        Page<TicketResponseDto> result = ticketRepository
                .findByEventId(eventId, pageable)
                .map(ticketMapper::toResponseDto);

        return PageModel.from(result);
    }

    @Override
    @Cacheable(
            cacheNames = CacheConfig.TICKET_CHECKED_IN_EVENT_CACHE,
            key = "#eventId"
    )
    public List<TicketResponseDto> getCheckedInTicketsByEvent(Long eventId) {

        log.info("Fetching checked-in tickets for eventId={}", eventId);

        return ticketRepository
                .findByEventIdAndStatus(eventId, TicketStatus.CHECKED_IN)
                .stream()
                .map(ticketMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.TICKET_BY_NUMBER_CACHE, key = "#ticketNumber"),
            @CacheEvict(cacheNames = CacheConfig.TICKET_BY_ATTENDEE_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.TICKET_BY_EVENT_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.TICKET_CHECKED_IN_EVENT_CACHE, allEntries = true)
    })
    public TicketResponseDto checkInTicket(String ticketNumber) {

        Ticket ticket = ticketRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> {
                    log.error("Check-in failed. Ticket not found. ticketNumber={}", ticketNumber);
                    return new TicketNotFoundException("Ticket Not Found: " + ticketNumber);
                });

        switch (ticket.getStatus()) {

            case CANCELLED -> {
                log.error("Check-in failed. Cancelled ticket. ticketNumber={}", ticketNumber);
                throw new TicketNotValidException("Cannot check-in cancelled ticket");
            }

            case CHECKED_IN -> {
                log.error("Check-in failed. Ticket already checked in. ticketNumber={}", ticketNumber);
                throw new TicketAlreadyUsedException("Ticket already checked in");
            }

            case ISSUED -> {
                ticket.setStatus(TicketStatus.CHECKED_IN);
                ticket.setCheckedInAt(LocalDateTime.now());
            }

            default -> {
                log.error("Check-in failed. Invalid status={} ticketNumber={}",
                        ticket.getStatus(), ticketNumber);
                throw new TicketNotValidException("Invalid ticket status");
            }
        }

        Ticket saved = ticketRepository.save(ticket);

        log.info("Ticket checked-in successfully. ticketNumber={}", ticketNumber);

        return ticketMapper.toResponseDto(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.TICKET_BY_NUMBER_CACHE, key = "#result.ticketNumber"),
            @CacheEvict(cacheNames = CacheConfig.TICKET_BY_ATTENDEE_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.TICKET_BY_EVENT_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.TICKET_CHECKED_IN_EVENT_CACHE, allEntries = true)
    })
    public TicketResponseDto cancelTicket(Long id) {

        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Cancel failed. Ticket not found. id={}", id);
                    return new TicketNotFoundException("Ticket Not Found: " + id);
                });

        switch (ticket.getStatus()) {

            case CANCELLED -> {
                log.error("Cancel failed. Ticket already cancelled. id={}", id);
                throw new TicketNotValidException("Ticket already cancelled");
            }

            case CHECKED_IN -> {
                log.error("Cancel failed. Checked-in ticket cannot be cancelled. id={}", id);
                throw new TicketNotValidException("Cannot cancel checked-in ticket");
            }

            case ISSUED -> ticket.setStatus(TicketStatus.CANCELLED);

            default -> {
                log.error("Cancel failed. Invalid status={} id={}", ticket.getStatus(), id);
                throw new TicketNotValidException("Invalid ticket status");
            }
        }

        Ticket saved = ticketRepository.save(ticket);

        log.info("Ticket cancelled successfully. ticketNumber={}, id={}",
                saved.getTicketNumber(), id);

        return ticketMapper.toResponseDto(saved);
    }

    /**
     * The payload to encode, tolerating tickets issued before the column held
     * one. Rebuilding costs nothing and beats encoding a stale UUID.
     */
    private String qrPayloadFor(Ticket ticket, Event event) {
        if (TicketQrPayload.describes(ticket.getQrCodeData(), ticket.getTicketNumber())) {
            return ticket.getQrCodeData();
        }
        return TicketQrPayload.build(
                event == null ? null : event.getTitle(),
                event == null ? null : event.getStartDateTime(),
                ticket.getTicketNumber());
    }

    private String generateTicketNumber() {
        return "TKT-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }
}