package org.example.mapper;

import org.example.models.dto.TrackingDTOs.*;
import org.example.models.entity.Tracking;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface TrackingMapper {

    @Mapping(source = "parcel.id", target = "parcelId")
    @Mapping(source = "event.eventName", target = "eventName")
    TrackingResponseDTO toDTO(Tracking entity);

    @Mapping(source = "parcelId", target = "parcel.id")
    @Mapping(source = "eventId", target = "event.id")
    Tracking toEntity(TrackingCreateDTO dto);

    //kivettük az updatet, mert id változtatásnak vette és annak nem örült (kézzel kezeljül a serviceben)
}
