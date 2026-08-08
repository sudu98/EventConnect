package com.project.eventconnect.modules.notification.exception;

public class NotificationAlreadyActiveException extends RuntimeException {
    public NotificationAlreadyActiveException(Long id) {
        super("Notification is already active (not deleted): " + id);
    }
}