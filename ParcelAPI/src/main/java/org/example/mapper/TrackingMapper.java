package org.example.mapper;

import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.models.entity.Tracking;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TrackingMapper {

    @Mapping(source = "parcel.id", target = "parcelId")
    @Mapping(source = "apm.id", target = "apmId")
    @Mapping(source = "apm.apmCode", target = "apmCode")
    TrackingResponseDTO toDTO(Tracking entity);
}
