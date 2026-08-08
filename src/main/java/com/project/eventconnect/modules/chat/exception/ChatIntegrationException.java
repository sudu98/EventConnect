package com.project.eventconnect.modules.chat.exception;

/**
 * Thrown when the Gemini API returns an unexpected or error response.
 */
public class ChatIntegrationException extends RuntimeException {

    public ChatIntegrationException(String message) {
        super(message);
    }

    public ChatIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
