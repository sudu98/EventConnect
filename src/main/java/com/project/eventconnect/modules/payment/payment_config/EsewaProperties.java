package com.project.eventconnect.modules.payment.payment_config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "esewa")
public class EsewaProperties {

    /** eSewa product code, e.g. "INTENT" */
    private String productCode;

    /** HmacSHA256 access key provided by eSewa */
    private String accessKey;

    /** Base URL of the eSewa Intent Payment API (without trailing slash) */
    private String baseUrl;

    /** Publicly accessible URL eSewa will POST the payment callback to */
    private String callbackUrl;

    /** URL to redirect the user after payment is completed */
    private String redirectUrl;
}