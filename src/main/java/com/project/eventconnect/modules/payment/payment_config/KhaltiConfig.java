package com.project.eventconnect.modules.payment.payment_config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@Slf4j
@RequiredArgsConstructor
@EnableConfigurationProperties(KhaltiProperties.class)
public class KhaltiConfig {

    private final KhaltiProperties khaltiProperties;

    /** Separate from the eSewa client so the two gateways cannot share defaults by accident. */
    @Bean
    public RestClient khaltiRestClient() {
        return RestClient.builder()
                .defaultHeader("Accept", "application/json")
                .build();
    }

    /**
     * Warns instead of failing, so the app still starts for everyone working on
     * unrelated features. Khalti calls then fail with an explicit message from
     * {@code KhaltiClient} rather than a bare 401 from the gateway.
     */
    @PostConstruct
    void warnIfUnconfigured() {
        if (khaltiProperties.isMockEnabled()) {
            // A mock that reports every payment as Completed next to a live key
            // is a way to give away real tickets. Refuse to start instead.
            if (khaltiProperties.isConfigured()
                    && khaltiProperties.getSecretKey().startsWith("live_secret_key_")) {
                throw new IllegalStateException(
                        "khalti.mock-enabled=true with a LIVE Khalti key. The mock confirms every "
                                + "payment without charging anyone — refusing to start.");
            }
            log.warn("Khalti MOCK gateway enabled — payments are simulated and always succeed.");
            return;
        }
        if (!khaltiProperties.isConfigured()) {
            log.warn("Khalti has no secret key — /api/v1/payments/khalti/** will refuse to run. "
                    + "Set KHALTI_SECRET_KEY from test-admin.khalti.com to enable it.");
        } else if (khaltiProperties.getSecretKey().startsWith("test_secret_key_")) {
            log.warn("Khalti is running on a SANDBOX key. Payments are test-only.");
        }
    }
}
