package com.project.eventconnect.modules.payment.exception;

public class KhaltiIntegrationException extends RuntimeException {
    public KhaltiIntegrationException(String message) {
        super(message);
    }

    public KhaltiIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
