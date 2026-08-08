package com.project.eventconnect.modules.payment.client;

import com.project.eventconnect.modules.payment.dto.request.KhaltiInitiateRequest;
import com.project.eventconnect.modules.payment.dto.response.KhaltiInitiateResponse;
import com.project.eventconnect.modules.payment.dto.response.KhaltiLookupResponse;
import com.project.eventconnect.modules.payment.exception.KhaltiIntegrationException;
import com.project.eventconnect.modules.payment.payment_config.KhaltiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stands in for Khalti so the whole booking → confirmed → ticket → QR chain can
 * be demonstrated without a merchant account.
 *
 * <p>Deliberately replaces <em>only</em> the two HTTP calls. Everything that
 * matters — the service, the amount cross-check, the controller, the security
 * rules, the frontend redirect and verify — runs exactly as it does against the
 * real gateway, so this exercises the integration rather than bypassing it.
 *
 * <p><b>Every payment here succeeds without money moving.</b> It is active only
 * when {@code khalti.mock-enabled=true}, and {@code KhaltiConfig} refuses to
 * start if that is ever combined with a live key.
 */
@Component
@Slf4j
@ConditionalOnProperty(prefix = "khalti", name = "mock-enabled", havingValue = "true")
public class MockKhaltiClient extends KhaltiClient {

    /** pidx → amount in paisa, so lookup can echo back what initiate was told. */
    private final Map<String, Long> issued = new ConcurrentHashMap<>();

    private final KhaltiProperties khaltiProperties;

    public MockKhaltiClient(KhaltiProperties khaltiProperties,
                            @Qualifier("khaltiRestClient") RestClient khaltiRestClient) {
        super(khaltiProperties, khaltiRestClient);
        this.khaltiProperties = khaltiProperties;
        log.warn("""
                KHALTI MOCK GATEWAY IS ACTIVE. Every Khalti payment will be \
                reported as Completed without any money moving. This must never \
                run anywhere real — unset khalti.mock-enabled to disable.""");
    }

    @Override
    public KhaltiInitiateResponse initiate(KhaltiInitiateRequest request) {
        String pidx = "mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        issued.put(pidx, request.getAmount());

        KhaltiInitiateResponse response = new KhaltiInitiateResponse();
        response.setPidx(pidx);
        // Send the browser straight back to the return URL, the same shape
        // Khalti uses. No fake checkout screen — the point is to exercise our
        // redirect-and-verify handling, not to imitate someone else's UI.
        response.setPaymentUrl(request.getReturnUrl()
                + (request.getReturnUrl().contains("?") ? "&" : "?")
                + "pidx=" + pidx
                + "&status=Completed"
                + "&purchase_order_id=" + request.getPurchaseOrderId());
        response.setExpiresIn(3600L);

        log.warn("MOCK Khalti initiate. pidx={}, amountPaisa={} (no real payment)",
                pidx, request.getAmount());
        return response;
    }

    @Override
    public KhaltiLookupResponse lookup(String pidx) {
        Long amount = issued.get(pidx);
        if (amount == null) {
            // Mirrors the real gateway rejecting an unknown pidx rather than
            // inventing a success, so the failure path stays demonstrable.
            throw new KhaltiIntegrationException("MOCK Khalti: unknown pidx " + pidx);
        }

        KhaltiLookupResponse response = new KhaltiLookupResponse();
        response.setPidx(pidx);
        response.setStatus("Completed");
        response.setTotalAmount(amount);
        response.setTransactionId("MOCKTXN-" + pidx.substring(5, 13).toUpperCase());
        response.setFee(0L);
        response.setRefunded(false);

        log.warn("MOCK Khalti lookup. pidx={} -> Completed (no real payment)", pidx);
        return response;
    }

    /** Present so the field is used and the mock reports which URL it echoes to. */
    public String returnUrl() {
        return khaltiProperties.getReturnUrl();
    }
}
