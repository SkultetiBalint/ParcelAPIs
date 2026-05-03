package org.example.mapper;

import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.models.entity.Parcel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ParcelMapper {

    @Mapping(source = "sender.email", target = "senderEmail")
    @Mapping(source = "receiver.email", target = "receiverEmail")
    @Mapping(source = "targetApm.id", target = "targetApmId")
    @Mapping(source = "targetApm.apmCode", target = "targetApmCode")
    ParcelResponseDTO toDTO(Parcel parcel);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "sender", ignore = true)
    @Mapping(target = "receiver", ignore = true)
    @Mapping(target = "targetApm", ignore = true)
    @Mapping(target = "currentStatus", ignore = true)
    @Mapping(target = "pickupCode", ignore = true)
    @Mapping(target = "pickupDeadline", ignore = true)
    @Mapping(target = "deliveredToApmAt", ignore = true)
    @Mapping(target = "pickedUpAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "trackings", ignore = true)
    Parcel toEntity(ParcelCreateDTO dto);

    @Mapping(target = "sender", ignore = true)
    @Mapping(target = "receiver", ignore = true)
    @Mapping(target = "targetApm", ignore = true)
    @Mapping(target = "currentStatus", ignore = true)
    @Mapping(target = "pickupCode", ignore = true)
    @Mapping(target = "pickupDeadline", ignore = true)
    @Mapping(target = "deliveredToApmAt", ignore = true)
    @Mapping(target = "pickedUpAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "trackings", ignore = true)
    void updateEntity(ParcelUpdateDTO dto, @MappingTarget Parcel parcel);
}
