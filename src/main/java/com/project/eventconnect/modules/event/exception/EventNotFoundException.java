package com.project.eventconnect.modules.event.exception;

public class EventNotFoundException extends RuntimeException {
    public EventNotFoundException(String message) {

        super("Event Not Found"+ message);
    }
}