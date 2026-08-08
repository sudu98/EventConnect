package com.project.eventconnect.modules.payment.client;

import com.project.eventconnect.modules.payment.dto.request.EsewaCancelRequest;
import com.project.eventconnect.modules.payment.dto.request.EsewaInitializeRequest;
import com.project.eventconnect.modules.payment.dto.request.EsewaStatusCheckRequest;
import com.project.eventconnect.modules.payment.dto.response.EsewaCancelResponse;
import com.project.eventconnect.modules.payment.dto.response.EsewaInitializeResponse;
import com.project.eventconnect.modules.payment.dto.response.EsewaStatusCheckResponse;
import com.project.eventconnect.modules.payment.exception.EsewaIntegrationException;
import com.project.eventconnect.modules.payment.payment_config.EsewaProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * HTTP client for all eSewa Intent Payment API operations.
 *
 * Endpoints consumed:
 *   POST {baseUrl}/book   — initialise/book a payment
 *   POST {baseUrl}/status — check transaction status
 *   POST {baseUrl}/cancel — cancel a booked payment
 */
import org.springframework.beans.factory.annotation.Qualifier;

@Component
@Slf4j
public class EsewaIntentClient {

    private final EsewaProperties esewaProperties;
    private final RestClient esewaRestClient;

    public EsewaIntentClient(
            EsewaProperties esewaProperties,
            @Qualifier("esewaRestClient") RestClient esewaRestClient) {
        this.esewaProperties = esewaProperties;
        this.esewaRestClient = esewaRestClient;
    }

    /**
     * Calls eSewa's Book Payment API.
     *
     * @param request fully-built request with signature
     * @return eSewa's booking response containing booking_id and deeplink
     */
    public EsewaInitializeResponse book(EsewaInitializeRequest request) {
        String url = esewaProperties.getBaseUrl() + "/book";
        log.info("Calling eSewa book API. url={}, transactionUuid={}", url, request.getTransactionUuid());
        try {
            EsewaInitializeResponse response = esewaRestClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(EsewaInitializeResponse.class);

            if (response == null) {
                throw new EsewaIntegrationException("eSewa /book returned null response");
            }
            if (!"IP-201".equals(response.getCode())) {
                log.error("eSewa /book failed. code={}, error={}", response.getCode(), response.getErrorMessage());
                throw new EsewaIntegrationException(
                        "eSewa booking failed: " + response.getErrorMessage()
                );
            }
            log.info("eSewa /book success. bookingId={}", response.getData().getBookingId());
            return response;

        } catch (RestClientResponseException ex) {
            log.error("eSewa /book HTTP error. status={}, body={}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new EsewaIntegrationException("eSewa /book HTTP error: " + ex.getMessage(), ex);
        }
    }

    /**
     * Calls eSewa's Transaction Status Check API.
     *
     * @param request signed status check request
     * @return status response from eSewa
     */
    public EsewaStatusCheckResponse checkStatus(EsewaStatusCheckRequest request) {
        String url = esewaProperties.getBaseUrl() + "/status";
        log.info("Calling eSewa status API. url={}, bookingId={}", url, request.getBookingId());
        try {
            EsewaStatusCheckResponse response = esewaRestClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(EsewaStatusCheckResponse.class);

            if (response == null) {
                throw new EsewaIntegrationException("eSewa /status returned null response");
            }
            log.info("eSewa /status response. code={}, status={}",
                    response.getCode(),
                    response.getData() != null ? response.getData().getStatus() : "N/A");
            return response;

        } catch (RestClientResponseException ex) {
            log.error("eSewa /status HTTP error. status={}, body={}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new EsewaIntegrationException("eSewa /status HTTP error: " + ex.getMessage(), ex);
        }
    }

    /**
     * Calls eSewa's Cancel Payment API.
     *
     * @param request signed cancel request
     * @return cancel response from eSewa
     */
    public EsewaCancelResponse cancel(EsewaCancelRequest request) {
        String url = esewaProperties.getBaseUrl() + "/cancel";
        log.info("Calling eSewa cancel API. url={}, bookingId={}", url, request.getBookingId());
        try {
            EsewaCancelResponse response = esewaRestClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(EsewaCancelResponse.class);

            if (response == null) {
                throw new EsewaIntegrationException("eSewa /cancel returned null response");
            }
            log.info("eSewa /cancel response. code={}", response.getCode());
            return response;

        } catch (RestClientResponseException ex) {
            log.error("eSewa /cancel HTTP error. status={}, body={}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new EsewaIntegrationException("eSewa /cancel HTTP error: " + ex.getMessage(), ex);
        }
    }
}
