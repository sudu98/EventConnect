package com.project.eventconnect.modules.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WebSocketNotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public void sendNotification(Long userId, String message) {

        String destination = "/topic/notifications/" + userId;

        messagingTemplate.convertAndSend(destination, message);
    }
}