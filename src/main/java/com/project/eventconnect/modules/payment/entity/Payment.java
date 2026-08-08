package com.project.eventconnect.modules.payment.entity;


import com.project.eventconnect.modules.booking.entity.Booking;
import com.project.eventconnect.modules.payment.enums.PaymentMethod;
import com.project.eventconnect.modules.payment.enums.PaymentProvider;
import com.project.eventconnect.modules.payment.enums.PaymentStatus;
import com.project.eventconnect.shared.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Payment extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    // Merchant Transaction UUID
    @Column(name = "transaction_uuid", nullable = false, unique = true)
    private String transactionUuid;

    // eSewa Booking ID
    @Column(name = "esewa_booking_id", unique = true)
    private String esewaBookingId;

    /** Khalti's handle for the attempt; every lookup keys off it. */
    @Column(name = "khalti_pidx", unique = true)
    private String khaltiPidx;

    // eSewa Correlation ID
    @Column(name = "correlation_id")
    private String correlationId;

    // Final eSewa Transaction Reference
    @Column(name = "reference_code")
    private String referenceCode;

    // Gateway Transaction ID (optional)
    @Column(name = "transaction_id")
    private String transactionId;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentProvider provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod method;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String gatewayResponseJson;

    @Column(columnDefinition = "TEXT")
    private String callbackPayload;

    @Column
    private Boolean callbackReceived = false;
}