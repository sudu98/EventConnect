package com.project.eventconnect.shared.exception;

/**
 * Thrown when an external file/image storage operation fails
 * (e.g. Supabase Storage / S3-compatible API errors: 403, 5xx, connection timeout).
 * Mapped to HTTP 502 BAD_GATEWAY in GlobalExceptionHandler.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
