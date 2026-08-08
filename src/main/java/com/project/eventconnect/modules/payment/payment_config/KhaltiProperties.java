package com.project.eventconnect.modules.payment.payment_config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "khalti")
public class KhaltiProperties {

    /**
     * Sandbox keys come from test-admin.khalti.com and start with
     * {@code test_secret_key_}. Sent as {@code Authorization: Key <value>} —
     * Khalti authenticates the merchant by this header rather than by signing
     * each payload the way eSewa does.
     */
    private String secretKey;

    /** {@code https://dev.khalti.com/api/v2} for sandbox, {@code https://khalti.com/api/v2} live. */
    private String baseUrl;

    /**
     * Where Khalti sends the browser after checkout. Note this is a *redirect*,
     * not a server-to-server callback, so unlike eSewa it needs no public
     * tunnel — and its query parameters must never be trusted on their own.
     */
    private String returnUrl;

    /** Root of the site, which Khalti shows the payer during checkout. */
    private String websiteUrl;

    /**
     * Swaps the real gateway for an in-memory stub so the booking → confirmed →
     * ticket chain can be demonstrated without a Khalti account.
     *
     * <p>Off unless explicitly switched on, and refuses to run alongside a live
     * key — see {@code KhaltiConfig}. Never enable this anywhere real: every
     * payment "succeeds" without a rupee changing hands.
     */
    private boolean mockEnabled = false;

    public boolean isConfigured() {
        return secretKey != null && !secretKey.isBlank();
    }
}
