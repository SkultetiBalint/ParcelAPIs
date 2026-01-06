package org.example.mapper;

import org.example.models.dto.ClientDTOs.ClientCreateDTO;
import org.example.models.dto.ClientDTOs.ClientResponseDTO;
import org.example.models.dto.ClientDTOs.ClientUpdateDTO;
import org.example.models.entity.Client;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ClientMapper {

    ClientResponseDTO toDTO(Client client);

    List<ClientResponseDTO> toDTO(List<Client> clients);

    Client toEntity(ClientCreateDTO createDTO);

    void updateEntity(ClientUpdateDTO updateDTO, @MappingTarget Client client);
}
