package org.example.mapper;

import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.models.entity.Parcel;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface ParcelMapper {

    @Mapping(source = "sender.email", target = "senderEmail")
    @Mapping(source = "receiver.email", target = "receiverEmail")
    ParcelResponseDTO toDTO(Parcel parcel);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "sender", ignore = true)
    @Mapping(target = "receiver", ignore = true)
    Parcel toEntity(ParcelCreateDTO dto);

    void updateEntity(ParcelUpdateDTO dto, @MappingTarget Parcel parcel);
}
