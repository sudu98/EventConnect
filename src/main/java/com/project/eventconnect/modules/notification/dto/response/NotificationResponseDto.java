package com.project.eventconnect.modules.notification.dto.response;


import com.project.eventconnect.modules.notification.enums.NotificationStatus;
import com.project.eventconnect.modules.notification.enums.NotificationType;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponseDto implements Serializable {
    private Long id;
    private Long userId;
    private NotificationType type;
    private String templateCode;
    private String subject;
    private String message;
    private NotificationStatus status;
    private LocalDateTime scheduledAt;
    private LocalDateTime sentAt;
    private LocalDateTime readAt;
    private String metaJson;
    private LocalDateTime createdAt;
    private LocalDateTime modifiedAt;
}