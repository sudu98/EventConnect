package com.project.eventconnect.modules.notification.service;


import com.project.eventconnect.config.cache_config.CacheConfig;
import com.project.eventconnect.modules.notification.dto.request.NotificationRequestDto;
import com.project.eventconnect.modules.notification.dto.response.NotificationResponseDto;
import com.project.eventconnect.modules.notification.dto.response.NotificationSummaryDto;
import com.project.eventconnect.modules.notification.entity.Notification;
import com.project.eventconnect.modules.notification.enums.NotificationStatus;
import com.project.eventconnect.modules.notification.enums.NotificationType;
import com.project.eventconnect.modules.notification.exception.InvalidNotificationStatusTransitionException;
import com.project.eventconnect.modules.notification.exception.NotificationNotFoundException;
import com.project.eventconnect.modules.notification.mapper.NotificationMapper;
import com.project.eventconnect.modules.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository repository;
    private final NotificationMapper mapper;

    @Override
    @Caching(evict = {@CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#dto.userId"), @CacheEvict(value = CacheConfig.NOTIFICATION_UNREAD_COUNT_CACHE, key = "#dto.userId")})
    public NotificationResponseDto create(NotificationRequestDto dto) {
        log.info("Creating notification for userId={} type={} templateCode={}", dto.getUserId(), dto.getType(), dto.getTemplateCode());
        Notification saved = repository.save(mapper.toEntity(dto));
        log.debug("Notification created with id={} for userId={}", saved.getId(), saved.getUserId());
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.NOTIFICATION_BY_ID_CACHE, key = "#id")
    public NotificationResponseDto findById(Long id) {
        log.debug("Fetching notification by id={}", id);
        return mapper.toResponse(getActiveOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#userId")
    public Page<NotificationSummaryDto> findAllByUser(Long userId, Pageable pageable) {
        log.debug("Fetching all notifications for userId={} page={} size={}", userId, pageable.getPageNumber(), pageable.getPageSize());
        return repository.findByUserIdAndDeletedAtIsNull(userId, pageable).map(mapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#userId + '_status_' + #status")
    public Page<NotificationSummaryDto> findByUserAndStatus(Long userId, NotificationStatus status, Pageable pageable) {
        log.debug("Fetching notifications for userId={} status={} page={}", userId, status, pageable.getPageNumber());
        return repository.findByUserIdAndStatusAndDeletedAtIsNull(userId, status, pageable).map(mapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#userId + '_type_' + #type")
    public Page<NotificationSummaryDto> findByUserAndType(Long userId, NotificationType type, Pageable pageable) {
        log.debug("Fetching notifications for userId={} type={} page={}", userId, type, pageable.getPageNumber());
        return repository.findByUserIdAndTypeAndDeletedAtIsNull(userId, type, pageable).map(mapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.NOTIFICATION_UNREAD_COUNT_CACHE, key = "#userId")
    public long countUnread(Long userId) {
        log.debug("Counting unread notifications for userId={}", userId);
        long count = repository.countByUserIdAndStatusAndDeletedAtIsNull(userId, NotificationStatus.SENT);
        log.debug("Unread count for userId={} is {}", userId, count);
        return count;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponseDto> findPendingScheduled(Pageable pageable) {
        LocalDateTime now = LocalDateTime.now();
        log.debug("Fetching pending scheduled notifications due before {} page={} size={}", now, pageable.getPageNumber(), pageable.getPageSize());
        Page<NotificationResponseDto> results = repository.findByStatusAndScheduledAtLessThanEqualAndDeletedAtIsNull(NotificationStatus.PENDING, now, pageable).map(mapper::toResponse);
        log.debug("Found {} pending scheduled notifications", results.getTotalElements());
        return results;
    }

    @Override
    @Caching(evict = {@CacheEvict(value = CacheConfig.NOTIFICATION_BY_ID_CACHE, key = "#id"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId + '_status_' + 'PENDING'"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId + '_status_' + 'SENT'"), @CacheEvict(value = CacheConfig.NOTIFICATION_UNREAD_COUNT_CACHE, key = "#result.userId")})
    public NotificationResponseDto markSent(Long id) {
        log.info("Marking notification id={} as SENT", id);
        Notification n = getActiveOrThrow(id);

        if (n.getStatus() != NotificationStatus.PENDING) {
            log.warn("Invalid transition: id={} is {} — cannot mark SENT", id, n.getStatus());
            throw new InvalidNotificationStatusTransitionException(id, n.getStatus(), NotificationStatus.SENT);
        }

        n.setStatus(NotificationStatus.SENT);
        n.setSentAt(LocalDateTime.now());
        NotificationResponseDto response = mapper.toResponse(repository.save(n));
        log.debug("Notification id={} marked as SENT at {}", id, n.getSentAt());
        return response;
    }

    @Override
    @Caching(evict = {@CacheEvict(value = CacheConfig.NOTIFICATION_BY_ID_CACHE, key = "#id"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId + '_status_' + 'SENT'"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId + '_status_' + 'READ'"), @CacheEvict(value = CacheConfig.NOTIFICATION_UNREAD_COUNT_CACHE, key = "#result.userId")})
    public NotificationResponseDto markRead(Long id) {
        log.info("Marking notification id={} as READ", id);
        Notification n = getActiveOrThrow(id);

        if (n.getStatus() != NotificationStatus.SENT) {
            log.warn("Invalid transition: id={} is {} — cannot mark READ", id, n.getStatus());
            throw new InvalidNotificationStatusTransitionException(id, n.getStatus(), NotificationStatus.READ);
        }

        n.setStatus(NotificationStatus.READ);
        n.setReadAt(LocalDateTime.now());
        NotificationResponseDto response = mapper.toResponse(repository.save(n));
        log.debug("Notification id={} marked as READ at {}", id, n.getReadAt());
        return response;
    }

    @Override
    @Caching(evict = {@CacheEvict(value = CacheConfig.NOTIFICATION_BY_ID_CACHE, key = "#id"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId + '_status_' + 'PENDING'"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#result.userId + '_status_' + 'FAILED'"), @CacheEvict(value = CacheConfig.NOTIFICATION_UNREAD_COUNT_CACHE, key = "#result.userId")})
    public NotificationResponseDto markFailed(Long id) {
        log.warn("Marking notification id={} as FAILED", id);
        Notification n = getActiveOrThrow(id);

        if (n.getStatus() != NotificationStatus.PENDING) {
            log.warn("Invalid transition: id={} is {} — cannot mark FAILED", id, n.getStatus());
            throw new InvalidNotificationStatusTransitionException(id, n.getStatus(), NotificationStatus.FAILED);
        }

        n.setStatus(NotificationStatus.FAILED);
        NotificationResponseDto response = mapper.toResponse(repository.save(n));
        log.debug("Notification id={} status set to FAILED", id);
        return response;
    }

    @Override
    @Caching(evict = {@CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#userId"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#userId + '_status_' + 'SENT'"), @CacheEvict(value = CacheConfig.NOTIFICATION_USER_CACHE, key = "#userId + '_status_' + 'READ'"), @CacheEvict(value = CacheConfig.NOTIFICATION_UNREAD_COUNT_CACHE, key = "#userId")})
    public void markAllReadByUser(Long userId) {
        log.info("Marking all SENT notifications as READ for userId={}", userId);
        int updated = repository.markAllSentAsReadByUser(userId, NotificationStatus.SENT, NotificationStatus.READ, LocalDateTime.now());
        log.debug("{} notification(s) marked as READ for userId={}", updated, userId);
    }

    private Notification getActiveOrThrow(Long id) {
        return repository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> {
            log.warn("Notification id={} not found or is soft-deleted", id);
            return new NotificationNotFoundException(id);
        });
    }
}