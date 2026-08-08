package com.project.eventconnect.modules.event.mapper;


import com.project.eventconnect.modules.event.dto.request.EventRequestDto;
import com.project.eventconnect.modules.event.dto.request.UpdateEventRequest;
import com.project.eventconnect.modules.event.dto.response.EventResponseDto;
import com.project.eventconnect.modules.event.entity.Event;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public abstract class EventMapper {

    @Mapping(target = "organizer.id", source = "organizerId")
    @Mapping(target = "category.id", source = "categoryId")
    @Mapping(target = "venue.id", source = "venueId")
    @Mapping(target = "eventImg", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    public abstract Event toEntity(EventRequestDto dto);

    @Mapping(target = "organizerId", source = "organizer.id")
    @Mapping(target = "organizerBusinessName", source = "organizer.businessName")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "venueName", source = "venue.name")
    @Mapping(target = "venueAddress", source = "venue.address")
    public abstract EventResponseDto toResponseDto(Event event);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "organizer", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "venue", ignore = true)
    @Mapping(target = "eventImg", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    public abstract void partialUpdateEntityFromDto(UpdateEventRequest dto, @MappingTarget Event entity);

}