package org.example.mapper;

import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.entity.Parcel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ParcelMapper {

    @Mapping(source = "sender.id", target = "senderId")
    @Mapping(source = "sender.email", target = "senderEmail")
    @Mapping(source = "sender.clientName", target = "senderName")
    @Mapping(source = "receiver.id", target = "receiverId")
    @Mapping(source = "receiver.email", target = "receiverEmail")
    @Mapping(source = "receiver.clientName", target = "receiverName")
    @Mapping(source = "targetApm.id", target = "targetApmId")
    @Mapping(source = "targetApm.apmCode", target = "targetApmCode")
    @Mapping(source = "targetApm.name", target = "targetApmName")
    ParcelResponseDTO toDTO(Parcel parcel);
}
