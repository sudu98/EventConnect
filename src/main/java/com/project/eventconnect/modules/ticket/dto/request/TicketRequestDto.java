package com.project.eventconnect.modules.ticket.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketRequestDto implements Serializable {
    @NotNull(message = "Booking Id is Required")
    private Long bookingId;

    private Long paymentId;

    @NotNull(message = "Event Id is Required")
    private Long eventId;

    @NotNull(message = "Attendee Id is Required")
    private Long attendeeId;
}
