package com.project.eventconnect.modules.ticket.exception;

public class TicketNotValidException extends RuntimeException {
    public TicketNotValidException(String message) {
        super(message);
    }
}