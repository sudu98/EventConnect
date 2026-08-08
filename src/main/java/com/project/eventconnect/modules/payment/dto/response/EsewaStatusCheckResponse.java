package com.project.eventconnect.modules.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Response from eSewa's POST /status endpoint.
 */
@Getter
@Setter
@NoArgsConstructor
public class EsewaStatusCheckResponse {

    private String code;
    private Data data;
    private String message;

    @JsonProperty("error_message")
    private String errorMessage;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Data {

        @JsonProperty("booking_id")
        private String bookingId;

        @JsonProperty("product_code")
        private String productCode;

        private String status;

        @JsonProperty("correlation_id")
        private String correlationId;

        @JsonProperty("transaction_id")
        private String transactionId;

        @JsonProperty("reference_code")
        private String referenceCode;

        @JsonProperty("updated_at")
        private String updatedAt;
    }
}
