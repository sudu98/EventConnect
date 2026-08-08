package com.project.eventconnect.modules.booking.dto.response;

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
public class BookingItemResponse implements Serializable {

    private Long id;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal lineTotal;
}