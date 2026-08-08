package com.project.eventconnect.modules.notification.exception;


import com.project.eventconnect.modules.notification.enums.NotificationStatus;

public class InvalidNotificationStatusTransitionException extends RuntimeException {
    public InvalidNotificationStatusTransitionException(
            Long id, NotificationStatus from, NotificationStatus to) {
        super("Cannot transition notification id=" + id + " from " + from + " to " + to);
    }
}