package com.project.eventconnect.modules.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EsewaInitializeResponse {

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

        private String deeplink;

        @JsonProperty("correlation_id")
        private String correlationId;
    }
}