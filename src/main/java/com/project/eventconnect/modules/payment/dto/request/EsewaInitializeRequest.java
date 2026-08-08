package com.project.eventconnect.modules.payment.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.math.BigDecimal;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EsewaInitializeRequest {

    @JsonProperty("product_code")
    private String productCode;

    private BigDecimal amount;

    @JsonProperty("transaction_uuid")
    private String transactionUuid;

    @JsonProperty("signed_field_names")
    private String signedFieldNames;

    private String signature;

    @JsonProperty("callback_url")
    private String callbackUrl;

    @JsonProperty("redirect_url")
    private String redirectUrl;

    private Map<String, Object> properties;
}