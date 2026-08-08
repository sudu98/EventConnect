package com.project.eventconnect.modules.rating.exception;

/**
 * Raised when the caller may not rate this event — no confirmed booking, or
 * the event has not started yet. Both rules exist to keep unearned ratings out
 * of the matrix the recommender learns from.
 */
public class RatingNotAllowedException extends RuntimeException {
    public RatingNotAllowedException(String message) {
        super(message);
    }
}
