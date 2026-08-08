package com.project.eventconnect.modules.payment.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Inbound callback payload sent by eSewa to our server
 * after a payment is completed (success or failure).
 *
 * eSewa POSTs this as application/json to our callback URL.
 */
@Getter
@Setter
@NoArgsConstructor
public class EsewaCallbackRequest {

    @JsonProperty("product_code")
    private String productCode;

    private String amount;

    @JsonProperty("reference_code")
    private String referenceCode;

    @JsonProperty("correlation_id")
    private String correlationId;

    private String status;

    private String signature;

    @JsonProperty("signed_field_names")
    private String signedFieldNames;
}
