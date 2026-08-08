package com.project.eventconnect.modules.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Reply from {@code POST /epayment/initiate/}. */
@Getter
@Setter
@NoArgsConstructor
public class KhaltiInitiateResponse {

    /** Khalti's payment identifier. Everything afterwards is looked up by this. */
    private String pidx;

    /** Hosted checkout page — the browser is sent here. */
    @JsonProperty("payment_url")
    private String paymentUrl;

    @JsonProperty("expires_at")
    private String expiresAt;

    @JsonProperty("expires_in")
    private Long expiresIn;
}
