package com.project.eventconnect.modules.ticket.dto.response;

import com.project.eventconnect.modules.ticket.enums.TicketStatus;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketResponseDto implements Serializable {
    private Long id;
    private Long bookingId;
    private Long paymentId;
    private Long eventId;
    private Long attendeeId;
    private String ticketNumber;
    private String qrCodeData;
    private TicketStatus ticketStatus;
    private LocalDateTime issuedAt;
    private LocalDateTime checkedInAt;
    private LocalDateTime createdAt;
    private LocalDateTime modifiedAt;

}