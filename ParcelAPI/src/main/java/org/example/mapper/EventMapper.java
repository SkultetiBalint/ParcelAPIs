package org.example.mapper;

import org.example.models.dto.EventDTOs.EventCreateDTO;
import org.example.models.dto.EventDTOs.EventResponseDTO;
import org.example.models.dto.EventDTOs.EventUpdateDTO;
import org.example.models.entity.Event;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface EventMapper {

    EventResponseDTO toDTO(Event event);

    Event toEntity(EventCreateDTO dto);

    void updateEntity(EventUpdateDTO dto, @MappingTarget Event event);
}
