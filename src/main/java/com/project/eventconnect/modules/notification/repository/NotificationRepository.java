package com.project.eventconnect.modules.notification.repository;


import com.project.eventconnect.modules.notification.entity.Notification;
import com.project.eventconnect.modules.notification.enums.NotificationStatus;
import com.project.eventconnect.modules.notification.enums.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Optional<Notification> findByIdAndDeletedAtIsNull(Long id);

    Page<Notification> findByUserIdAndDeletedAtIsNull(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndStatusAndDeletedAtIsNull(
            Long userId, NotificationStatus status, Pageable pageable);

    Page<Notification> findByUserIdAndTypeAndDeletedAtIsNull(
            Long userId, NotificationType type, Pageable pageable);

    long countByUserIdAndStatusAndDeletedAtIsNull(Long userId, NotificationStatus status);

    Page<Notification> findByStatusAndScheduledAtLessThanEqualAndDeletedAtIsNull(
            NotificationStatus status, LocalDateTime now, Pageable pageable);

    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.status = :readStatus, n.readAt = :now
            WHERE n.userId = :userId
              AND n.status = :sentStatus
              AND n.deletedAt IS NULL
            """)
    int markAllSentAsReadByUser(
            @Param("userId") Long userId,
            @Param("sentStatus") NotificationStatus sentStatus,
            @Param("readStatus") NotificationStatus readStatus,
            @Param("now") LocalDateTime now);
}