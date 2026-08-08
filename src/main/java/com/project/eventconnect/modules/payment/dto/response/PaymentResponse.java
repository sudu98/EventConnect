package com.project.eventconnect.modules.payment.dto.response;

import com.project.eventconnect.modules.booking.enums.BookingStatus;
import com.project.eventconnect.modules.payment.enums.PaymentMethod;
import com.project.eventconnect.modules.payment.enums.PaymentProvider;
import com.project.eventconnect.modules.payment.enums.PaymentStatus;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse implements Serializable {

    private Long id;
    private Long bookingId;
    private String transactionUuid;

    // eSewa Intent fields
    private String esewaBookingId;
    private String correlationId;
    private String referenceCode;

    /** Deeplink returned by eSewa — frontend opens this to redirect user to eSewa app */
    private String deeplink;

    private String transactionId;
    private String idempotencyKey;
    private PaymentProvider provider;
    private PaymentMethod method;
    private BigDecimal amount;
    private PaymentStatus paymentStatus;
    private BookingStatus bookingStatus;
    private String gatewayResponseJson;
    private TicketResponseDto ticket;
}