package com.project.eventconnect.modules.booking.dto.request;


import com.project.eventconnect.modules.booking.enums.CurrencyCode;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BookingCreateRequest implements Serializable {

    @NotNull(message = "Event id is required")
    private Long eventId;

    @NotNull(message = "Attendee id is required")
    private Long attendeeId;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    @NotNull(message = "currency is required")
    private CurrencyCode currency;
}