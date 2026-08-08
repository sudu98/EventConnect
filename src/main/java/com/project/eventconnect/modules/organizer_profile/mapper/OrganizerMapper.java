package com.project.eventconnect.modules.organizer_profile.mapper;

import com.project.eventconnect.modules.organizer_profile.dto.request.OrganizerRequest;
import com.project.eventconnect.modules.organizer_profile.dto.request.UpdateOrganizerRequest;
import com.project.eventconnect.modules.organizer_profile.dto.response.OrganizerResponse;
import com.project.eventconnect.modules.organizer_profile.entity.Organizer;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OrganizerMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "lastName", source = "user.lastName")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "role", source = "user.roleRequest")
    @Mapping(target = "profileImageUrl", source = "profileImageUrl")
    OrganizerResponse toDto(Organizer organizer);


    @Mapping(target = "user", ignore = true)
    @Mapping(target = "organizerStatus", ignore = true)
    @Mapping(target = "profileImageUrl", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    Organizer toEntity(OrganizerRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "organizerStatus", ignore = true)
    @Mapping(target = "profileImageUrl", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    void partialUpdateEntityFromDto(UpdateOrganizerRequest dto, @MappingTarget Organizer entity);

}