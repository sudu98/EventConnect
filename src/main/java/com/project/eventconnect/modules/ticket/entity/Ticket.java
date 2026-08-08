package com.project.eventconnect.modules.ticket.entity;


import com.project.eventconnect.modules.booking.entity.Booking;
import com.project.eventconnect.modules.payment.entity.Payment;
import com.project.eventconnect.modules.ticket.enums.TicketStatus;
import com.project.eventconnect.shared.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @Column(name = "event_id", nullable = false)
    private Long eventId;

    @Column(name = "attendee_id", nullable = false)
    private Long attendeeId;

    @Column(name = "ticket_number", nullable = false, unique = true)
    private String ticketNumber;

    @Column(name = "qr_code_data", nullable = false)
    private String qrCodeData;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TicketStatus status;

    @Column(name = "issued_at")
    private LocalDateTime issuedAt;

    @Column(name = "checked_in_at")
    private LocalDateTime checkedInAt;
}