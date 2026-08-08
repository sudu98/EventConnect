package com.project.eventconnect.modules.notification.controller;


import com.project.eventconnect.modules.notification.dto.request.NotificationRequestDto;
import com.project.eventconnect.modules.notification.dto.response.NotificationResponseDto;
import com.project.eventconnect.modules.notification.dto.response.NotificationSummaryDto;
import com.project.eventconnect.modules.notification.enums.NotificationStatus;
import com.project.eventconnect.modules.notification.enums.NotificationType;
import com.project.eventconnect.modules.notification.service.NotificationService;
import com.project.eventconnect.shared.resource.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<NotificationResponseDto> create(
            @Valid @RequestBody NotificationRequestDto dto) {
        return ApiResponse.success(notificationService.create(dto));
    }

    @GetMapping("/{id}")
    public ApiResponse<NotificationResponseDto> getById(@PathVariable Long id) {
        return ApiResponse.success(notificationService.findById(id));
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<Page<NotificationSummaryDto>> getAllByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ApiResponse.success(notificationService.findAllByUser(userId, pageable));
    }

    @GetMapping("/user/{userId}/status/{status}")
    public ApiResponse<Page<NotificationSummaryDto>> getByStatus(
            @PathVariable Long userId,
            @PathVariable NotificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ApiResponse.success(notificationService.findByUserAndStatus(userId, status, pageable));
    }

    @GetMapping("/user/{userId}/type/{type}")
    public ApiResponse<Page<NotificationSummaryDto>> getByType(
            @PathVariable Long userId,
            @PathVariable NotificationType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ApiResponse.success(notificationService.findByUserAndType(userId, type, pageable));
    }

    @GetMapping("/user/{userId}/unread-count")
    public ApiResponse<Long> countUnread(@PathVariable Long userId) {
        return ApiResponse.success(notificationService.countUnread(userId));
    }

    @GetMapping("/pending-scheduled")
    public ApiResponse<Page<NotificationResponseDto>> findPendingScheduled(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("scheduledAt").ascending());
        return ApiResponse.success(notificationService.findPendingScheduled(pageable));
    }

    @PatchMapping("/{id}/sent")
    public ApiResponse<NotificationResponseDto> markSent(@PathVariable Long id) {
        return ApiResponse.success(notificationService.markSent(id));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<NotificationResponseDto> markRead(@PathVariable Long id) {
        return ApiResponse.success(notificationService.markRead(id));
    }

    @PatchMapping("/{id}/failed")
    public ApiResponse<NotificationResponseDto> markFailed(@PathVariable Long id) {
        return ApiResponse.success(notificationService.markFailed(id));
    }

    @PatchMapping("/user/{userId}/read-all")
    public ApiResponse<Void> markAllRead(@PathVariable Long userId) {
        notificationService.markAllReadByUser(userId);
        return ApiResponse.success(null);
    }
}