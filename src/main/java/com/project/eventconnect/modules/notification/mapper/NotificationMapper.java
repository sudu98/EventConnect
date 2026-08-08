package com.project.eventconnect.modules.notification.mapper;


import com.project.eventconnect.modules.notification.dto.request.NotificationRequestDto;
import com.project.eventconnect.modules.notification.dto.response.NotificationResponseDto;
import com.project.eventconnect.modules.notification.dto.response.NotificationSummaryDto;
import com.project.eventconnect.modules.notification.entity.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;


@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "sentAt", ignore = true)
    @Mapping(target = "readAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    Notification toEntity(NotificationRequestDto dto);

    NotificationResponseDto toResponse(Notification entity);

    NotificationSummaryDto toSummary(Notification entity);

    List<NotificationResponseDto> toResponseList(List<Notification> list);

    List<NotificationSummaryDto> toSummaryList(List<Notification> list);
}