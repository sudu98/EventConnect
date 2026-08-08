package com.project.eventconnect.modules.notification.dto.request;

import com.project.eventconnect.modules.notification.enums.NotificationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateNotificationStatusRequestDto implements Serializable {

    @NotNull(message = "status is required")
    private NotificationStatus status;
}