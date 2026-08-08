package com.project.eventconnect.modules.notification.service;


import com.project.eventconnect.modules.notification.dto.request.NotificationRequestDto;
import com.project.eventconnect.modules.notification.dto.response.NotificationResponseDto;
import com.project.eventconnect.modules.notification.dto.response.NotificationSummaryDto;
import com.project.eventconnect.modules.notification.enums.NotificationStatus;
import com.project.eventconnect.modules.notification.enums.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface NotificationService {

    NotificationResponseDto create(NotificationRequestDto dto);

    NotificationResponseDto findById(Long id);

    Page<NotificationSummaryDto> findAllByUser(Long userId, Pageable pageable);

    Page<NotificationSummaryDto> findByUserAndStatus(Long userId, NotificationStatus status, Pageable pageable);

    Page<NotificationSummaryDto> findByUserAndType(Long userId, NotificationType type, Pageable pageable);

    NotificationResponseDto markSent(Long id);

    NotificationResponseDto markRead(Long id);

    NotificationResponseDto markFailed(Long id);

    void markAllReadByUser(Long userId);

    long countUnread(Long userId);

    Page<NotificationResponseDto> findPendingScheduled(Pageable pageable);
}