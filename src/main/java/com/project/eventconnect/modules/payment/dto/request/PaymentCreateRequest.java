package com.project.eventconnect.modules.payment.dto.request;

import com.project.eventconnect.modules.payment.enums.PaymentMethod;
import com.project.eventconnect.modules.payment.enums.PaymentProvider;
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
public class PaymentCreateRequest implements Serializable {

    @NotNull(message = "bookingId is required")
    private Long bookingId;

    @NotNull(message = "provider is required")
    private PaymentProvider provider;

    @NotNull(message = "method is required")
    private PaymentMethod method;
}