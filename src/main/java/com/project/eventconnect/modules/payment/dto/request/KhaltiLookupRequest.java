package com.project.eventconnect.modules.payment.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of {@code POST /epayment/lookup/} — the pidx and nothing else. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class KhaltiLookupRequest {

    private String pidx;
}
