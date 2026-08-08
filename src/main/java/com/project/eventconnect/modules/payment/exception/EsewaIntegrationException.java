package com.project.eventconnect.modules.payment.exception;

/**
 * Thrown when the eSewa Intent Payment API returns an unexpected or error response.
 */
public class EsewaIntegrationException extends RuntimeException {

    public EsewaIntegrationException(String message) {
        super(message);
    }

    public EsewaIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
