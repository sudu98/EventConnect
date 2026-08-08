package com.project.eventconnect.modules.booking.service;

import com.project.eventconnect.modules.booking.dto.request.BookingCancelRequest;
import com.project.eventconnect.modules.booking.dto.request.BookingCreateRequest;
import com.project.eventconnect.modules.booking.dto.response.BookingResponse;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.shared.resource.PageModel;

public interface BookingService {

    BookingResponse createBooking(BookingCreateRequest request);

    BookingResponse getBookingById(Long id);

    PageModel<BookingResponse> getBookings(int page, int size);

    BookingResponse cancelBooking(Long id, BookingCancelRequest request);

    /**
     * Administrative cancellation. Unlike the attendee path this also voids the
     * booking's outstanding tickets and notifies the attendee.
     */
    BookingResponse adminCancelBooking(Long id, BookingCancelRequest request);

    TicketResponseDto generateTicket(Long id);
}