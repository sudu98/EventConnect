package com.project.eventconnect.modules.booking.dto.response;

import com.project.eventconnect.modules.booking.enums.BookingStatus;
import com.project.eventconnect.modules.booking.enums.CurrencyCode;
import com.project.eventconnect.modules.payment.enums.PaymentStatus;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse implements Serializable {

    private Long id;
    private String bookingCode;
    private Long eventId;
    private Long attendeeId;
    private BookingStatus bookingStatus;
    private Integer totalTickets;
    private BigDecimal subtotalAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private CurrencyCode currency;
    private PaymentStatus paymentStatus;
    private LocalDateTime bookedAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime cancelledAt;
    private String cancelReason;
    private List<BookingItemResponse> items = new ArrayList<>();
    private List<TicketResponseDto> tickets = new ArrayList<>();
}