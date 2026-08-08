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
@EnableConfigurationProperties(EsewaProperties.class)
public class EsewaConfig {

    /**
     * The sandbox key eSewa publishes in its own integration docs. It is not a
     * secret, which is exactly why it must never reach production — anyone can
     * look it up and forge a callback.
     */
    private static final String BUNDLED_SANDBOX_ACCESS_KEY = "LB0REg8HUSw3MTYrI1s6JTE8Kyc6JyAqJiA3MQ==";

    private final EsewaProperties esewaProperties;

    /**
     * RestClient used by EsewaIntentClient.
     * A single shared instance is safe; RestClient is thread-safe.
     */
    @Bean
    public RestClient esewaRestClient() {
        return RestClient.builder()
                .defaultHeader("Accept", "application/json")
                .build();
    }

    /**
     * Warns rather than refuses to start.
     *
     * <p>Failing fast would be the stricter choice, but it would also take down
     * every local run and demo that legitimately uses the sandbox key. The
     * warning names the exact variable to set, which is what someone deploying
     * this actually needs.
     */
    @PostConstruct
    void warnIfUsingSandboxKey() {
        if (BUNDLED_SANDBOX_ACCESS_KEY.equals(esewaProperties.getAccessKey())) {
            log.warn("""
                    eSewa is running on the PUBLIC SANDBOX access key. Payments are \
                    test-only and callbacks are forgeable by anyone. Set the \
                    ESEWA_ACCESS_KEY environment variable before any real deployment.""");
        }
    }
}
