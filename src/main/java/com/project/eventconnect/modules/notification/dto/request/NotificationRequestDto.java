package com.project.eventconnect.modules.notification.dto.request;


import com.project.eventconnect.modules.notification.enums.NotificationType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequestDto implements Serializable {

    @NotNull(message = "userId is required")
    private Long userId;

    @NotNull(message = "type is required")
    private NotificationType type;

    @NotBlank(message = "templateCode is required")
    @Size(min = 3, max = 50, message = "templateCode must be between 3 and 50 characters")
    private String templateCode;

    @Size(max = 150, message = "subject must not exceed 150 characters")
    private String subject;

    @NotBlank(message = "message is required")
    @Size(min = 5, max = 1000, message = "message must be between 5 and 1000 characters")
    private String message;

    @Future(message = "scheduledAt must be a future date/time")
    private LocalDateTime scheduledAt;

    @Size(max = 500, message = "metaJson must not exceed 500 characters")
    private String metaJson;
}