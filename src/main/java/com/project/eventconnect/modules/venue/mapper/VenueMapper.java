package com.project.eventconnect.modules.venue.mapper;

import com.project.eventconnect.modules.venue.dto.request.UpdateVenueRequest;
import com.project.eventconnect.modules.venue.dto.request.VenueRequest;
import com.project.eventconnect.modules.venue.dto.response.VenueResponse;
import com.project.eventconnect.modules.venue.entity.Venue;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface VenueMapper {

    VenueResponse toDto(Venue venue);

    @Mapping(target = "venueImg", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    Venue toEntity(VenueRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "venueImg", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    void partialUpdateEntityFromDto(UpdateVenueRequest dto, @MappingTarget Venue entity);
}
