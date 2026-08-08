package com.project.eventconnect.modules.payment.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EsewaStatusCheckRequest {

    @JsonProperty("booking_id")
    private String bookingId;

    @JsonProperty("product_code")
    private String productCode;

    @JsonProperty("correlation_id")
    private String correlationId;

    @JsonProperty("signed_field_names")
    private String signedFieldNames;

    private String signature;
}
