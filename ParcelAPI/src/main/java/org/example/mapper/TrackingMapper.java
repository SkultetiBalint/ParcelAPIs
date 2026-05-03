package org.example.mapper;

import org.example.models.dto.TrackingDTOs.TrackingCreateDTO;
import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.models.entity.Tracking;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TrackingMapper {

    @Mapping(source = "parcel.id", target = "parcelId")
    @Mapping(source = "event.eventName", target = "eventName")
    @Mapping(source = "apm.id", target = "apmId")
    TrackingResponseDTO toDTO(Tracking entity);

    @Mapping(source = "parcelId", target = "parcel.id")
    @Mapping(source = "eventId", target = "event.id")
    @Mapping(source = "apmId", target = "apm.id")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "eventDate", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Tracking toEntity(TrackingCreateDTO dto);
}
