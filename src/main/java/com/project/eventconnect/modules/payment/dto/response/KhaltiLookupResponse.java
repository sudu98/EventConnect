package com.project.eventconnect.modules.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Reply from {@code POST /epayment/lookup/} — the authoritative payment state. */
@Getter
@Setter
@NoArgsConstructor
public class KhaltiLookupResponse {

    private String pidx;

    /** In paisa. Cross-checked against the booking before anything is confirmed. */
    @JsonProperty("total_amount")
    private Long totalAmount;

    /** Completed | Pending | Initiated | Refunded | Expired | User canceled */
    private String status;

    @JsonProperty("transaction_id")
    private String transactionId;

    private Long fee;

    private Boolean refunded;
}
