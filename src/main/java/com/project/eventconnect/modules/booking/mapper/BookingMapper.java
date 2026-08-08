package com.project.eventconnect.modules.booking.mapper;

import com.project.eventconnect.modules.booking.dto.response.BookingItemResponse;
import com.project.eventconnect.modules.booking.dto.response.BookingResponse;
import com.project.eventconnect.modules.booking.entity.Booking;
import com.project.eventconnect.modules.booking.entity.BookingItem;
import com.project.eventconnect.modules.payment.entity.Payment;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.modules.ticket.entity.Ticket;
import org.springframework.stereotype.Component;

import java.util.List;
@Component
public class BookingMapper {

    public BookingResponse toResponse(Booking booking, List<BookingItem> bookingItems, List<Ticket> tickets) {
        BookingResponse response = new BookingResponse();

        response.setId(booking.getId());
        response.setBookingCode(booking.getBookingCode());
        response.setEventId(booking.getEvent().getId());
        response.setAttendeeId(booking.getAttendee().getId());
        response.setBookingStatus(booking.getBookingStatus());
        response.setTotalTickets(booking.getTotalTickets());
        response.setSubtotalAmount(booking.getSubtotalAmount());
        response.setTaxAmount(booking.getTaxAmount());
        response.setTotalAmount(booking.getTotalAmount());
        response.setCurrency(booking.getCurrency());
        Payment payment = booking.getPayment();
        response.setPaymentStatus(payment != null ? payment.getPaymentStatus() : null);
        response.setBookedAt(booking.getBookedAt());
        response.setConfirmedAt(booking.getConfirmedAt());
        response.setCancelledAt(booking.getCancelledAt());
        response.setCancelReason(booking.getCancelReason());
        response.setItems(
                bookingItems.stream()
                        .map(this::toItemResponse)
                        .toList()
        );
        response.setTickets(
                tickets.stream()
                        .map(this::toTicketResponse)
                        .toList()
        );

        return response;
    }

    public BookingItemResponse toItemResponse(BookingItem bookingItem) {
        BookingItemResponse response = new BookingItemResponse();

        response.setId(bookingItem.getId());
        response.setUnitPrice(bookingItem.getUnitPrice());
        response.setQuantity(bookingItem.getQuantity());
        response.setLineTotal(bookingItem.getLineTotal());

        return response;
    }

    public TicketResponseDto toTicketResponse(Ticket ticket) {
        TicketResponseDto response = new TicketResponseDto();


        response.setId(ticket.getId());
        response.setBookingId(ticket.getBooking() != null ? ticket.getBooking().getId() : null);
        response.setEventId(ticket.getEventId());
        response.setAttendeeId(ticket.getAttendeeId());
        response.setTicketNumber(ticket.getTicketNumber());
        response.setQrCodeData(ticket.getQrCodeData());
        response.setTicketStatus(ticket.getStatus());
        response.setIssuedAt(ticket.getIssuedAt());
        response.setCheckedInAt(ticket.getCheckedInAt());
        response.setCreatedAt(ticket.getCreatedAt());
        response.setModifiedAt(ticket.getModifiedAt());

        return response;
    }
}