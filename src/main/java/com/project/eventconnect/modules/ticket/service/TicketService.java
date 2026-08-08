package com.project.eventconnect.modules.ticket.service;

import com.project.eventconnect.modules.ticket.dto.request.TicketRequestDto;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.shared.resource.PageModel;

import java.util.List;

public interface TicketService {
    TicketResponseDto issueTicket(TicketRequestDto dto);

    TicketResponseDto getTicketsByTicketNumber(String ticketNumber);

    PageModel<TicketResponseDto> getTicketsByAttendee(Long attendeeId, int page, int size);

    PageModel<TicketResponseDto> getTicketsByEvent(Long eventId, int page, int size);

    List<TicketResponseDto> getCheckedInTicketsByEvent(Long eventId);

    TicketResponseDto checkInTicket(String ticketNumber);

    TicketResponseDto cancelTicket(Long id);

    /** Rebuilds the same PDF that was emailed at purchase, so it can be re-downloaded. */
    byte[] generateTicketPdf(String ticketNumber);

}
