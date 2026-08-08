package com.project.eventconnect.modules.payment.client;

import com.project.eventconnect.modules.payment.dto.request.KhaltiInitiateRequest;
import com.project.eventconnect.modules.payment.dto.request.KhaltiLookupRequest;
import com.project.eventconnect.modules.payment.dto.response.KhaltiInitiateResponse;
import com.project.eventconnect.modules.payment.dto.response.KhaltiLookupResponse;
import com.project.eventconnect.modules.payment.exception.KhaltiIntegrationException;
import com.project.eventconnect.modules.payment.payment_config.KhaltiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * HTTP client for Khalti's ePayment v2 API.
 *
 * <p>Endpoints consumed:
 * <pre>
 *   POST {baseUrl}/epayment/initiate/  — start a payment, get pidx + payment_url
 *   POST {baseUrl}/epayment/lookup/    — authoritative status for a pidx
 * </pre>
 *
 * <p>Authentication is a static merchant key in the {@code Authorization}
 * header, not a per-request signature. That is simpler than eSewa's HMAC but it
 * also means Khalti never signs anything it sends *back* — hence lookup being
 * the only trustworthy source of truth.
 */
@Component
@Slf4j
@ConditionalOnProperty(prefix = "khalti", name = "mock-enabled", havingValue = "false", matchIfMissing = true)
public class KhaltiClient {

    private final KhaltiProperties khaltiProperties;
    private final RestClient khaltiRestClient;

    public KhaltiClient(KhaltiProperties khaltiProperties,
                        @Qualifier("khaltiRestClient") RestClient khaltiRestClient) {
        this.khaltiProperties = khaltiProperties;
        this.khaltiRestClient = khaltiRestClient;
    }

    public KhaltiInitiateResponse initiate(KhaltiInitiateRequest request) {
        requireConfigured();
        String url = khaltiProperties.getBaseUrl() + "/epayment/initiate/";
        log.info("Calling Khalti initiate. url={}, purchaseOrderId={}, amountPaisa={}",
                url, request.getPurchaseOrderId(), request.getAmount());
        try {
            KhaltiInitiateResponse response = khaltiRestClient.post()
                    .uri(url)
                    .header(HttpHeaders.AUTHORIZATION, authHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(KhaltiInitiateResponse.class);

            if (response == null || response.getPidx() == null || response.getPaymentUrl() == null) {
                throw new KhaltiIntegrationException(
                        "Khalti initiate returned no pidx/payment_url");
            }
            log.info("Khalti initiate success. pidx={}", response.getPidx());
            return response;

        } catch (RestClientResponseException ex) {
            // Khalti puts field-level complaints in the body; without it the
            // message is just "400" and there is nothing to act on.
            log.error("Khalti initiate HTTP error. status={}, body={}",
                    ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new KhaltiIntegrationException(
                    "Khalti initiate failed: " + ex.getResponseBodyAsString(), ex);
        }
    }

    public KhaltiLookupResponse lookup(String pidx) {
        requireConfigured();
        String url = khaltiProperties.getBaseUrl() + "/epayment/lookup/";
        log.info("Calling Khalti lookup. url={}, pidx={}", url, pidx);
        try {
            KhaltiLookupResponse response = khaltiRestClient.post()
                    .uri(url)
                    .header(HttpHeaders.AUTHORIZATION, authHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new KhaltiLookupRequest(pidx))
                    .retrieve()
                    .body(KhaltiLookupResponse.class);

            if (response == null || response.getStatus() == null) {
                throw new KhaltiIntegrationException("Khalti lookup returned no status for pidx: " + pidx);
            }
            log.info("Khalti lookup result. pidx={}, status={}", pidx, response.getStatus());
            return response;

        } catch (RestClientResponseException ex) {
            log.error("Khalti lookup HTTP error. status={}, body={}",
                    ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new KhaltiIntegrationException(
                    "Khalti lookup failed: " + ex.getResponseBodyAsString(), ex);
        }
    }

    private String authHeader() {
        return "Key " + khaltiProperties.getSecretKey();
    }

    /**
     * Fails with a message that says what to do, rather than letting Khalti
     * answer 401 and leaving the reason to guesswork.
     */
    private void requireConfigured() {
        if (!khaltiProperties.isConfigured()) {
            throw new KhaltiIntegrationException(
                    "Khalti is not configured — set the KHALTI_SECRET_KEY environment variable "
                            + "to a key from test-admin.khalti.com");
        }
    }
}
