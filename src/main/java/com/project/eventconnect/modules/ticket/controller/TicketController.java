package com.project.eventconnect.modules.ticket.controller;


import com.project.eventconnect.modules.ticket.dto.request.TicketRequestDto;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.modules.ticket.service.TicketService;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TicketResponseDto> issueTicket(
            @Valid @RequestBody TicketRequestDto dto) {
        return ApiResponse.success(ticketService.issueTicket(dto));
    }

    @GetMapping("/{ticketNumber}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<TicketResponseDto> getTicket(
            @PathVariable String ticketNumber) {
        return ApiResponse.success(
                ticketService.getTicketsByTicketNumber(ticketNumber));
    }

    /**
     * Re-download of the ticket that was emailed at purchase. Returns the PDF
     * itself rather than an ApiResponse envelope so the browser can save it.
     *
     * <p>Deliberately no {@code produces = APPLICATION_PDF_VALUE}. That
     * attribute constrains <em>every</em> response for the request, error
     * bodies included — so when the ticket was missing, the JSON that
     * {@code GlobalExceptionHandler} produced could not be written at all and
     * the caller got {@code HttpMediaTypeNotAcceptableException} instead of a
     * clean 404. It also made the endpoint unreachable for any client sending
     * {@code Accept: application/json}. The content type is set explicitly on
     * the response below, which is what actually matters to the browser.
     */
    @GetMapping("/{ticketNumber}/pdf")
    public ResponseEntity<byte[]> downloadTicketPdf(@PathVariable String ticketNumber) {
        byte[] pdf = ticketService.generateTicketPdf(ticketNumber);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"ticket-" + ticketNumber + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/attendee/{attendeeId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<TicketResponseDto>> getByAttendee(
            @PathVariable Long attendeeId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                ticketService.getTicketsByAttendee(attendeeId, page, size));
    }

    @GetMapping("/event/{eventId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<TicketResponseDto>> getByEvent(
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                ticketService.getTicketsByEvent(eventId, page, size));
    }

    @GetMapping("/event/{eventId}/checked-in")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<TicketResponseDto>> getCheckedInTickets(
            @PathVariable Long eventId) {
        return ApiResponse.success(
                ticketService.getCheckedInTicketsByEvent(eventId));
    }

    @PostMapping("/{ticketNumber}/check-in")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<TicketResponseDto> checkIn(
            @PathVariable String ticketNumber) {
        return ApiResponse.success(
                ticketService.checkInTicket(ticketNumber));
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<TicketResponseDto> cancel(
            @PathVariable Long id) {
        return ApiResponse.success(
                ticketService.cancelTicket(id));
    }
}