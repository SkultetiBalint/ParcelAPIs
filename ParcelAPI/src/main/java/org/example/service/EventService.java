package org.example.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exception.NotFoundException;
import org.example.mapper.EventMapper;
import org.example.models.dto.EventDTOs.EventCreateDTO;
import org.example.models.dto.EventDTOs.EventResponseDTO;
import org.example.models.dto.EventDTOs.EventUpdateDTO;
import org.example.models.entity.Event;
import org.example.models.entity.Tracking;
import org.example.models.enums.EventStatusEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.repository.EventRepository;
import org.example.models.repository.TrackingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final TrackingRepository trackingRepository;
    private final EventMapper eventMapper;

    public List<EventResponseDTO> getAllEvents() {
        log.info("Fetching all ACTIVE events");

        return eventRepository.findAllByStatus(EventStatusEnum.ACTIVE)
                .stream()
                .map(eventMapper::toDTO)
                .toList();
    }

    public EventResponseDTO getEventById(Long id) {
        log.info("Fetching ACTIVE event with id: {}", id);

        Event event = eventRepository.findByIdAndStatus(id, EventStatusEnum.ACTIVE)
                .orElseThrow(() -> {
                    log.warn("Active event not found with id: {}", id);
                    return new NotFoundException(
                            OwnStatusCodeEnum.EVENT_NOT_FOUND,
                            "Active event not found: " + id
                    );
                });

        return eventMapper.toDTO(event);
    }

    @Transactional
    public EventResponseDTO createEvent(EventCreateDTO dto) {
        log.info("Creating event: {}", dto.getEventName());

        Event event = eventMapper.toEntity(dto);
        event.setStatus(EventStatusEnum.ACTIVE);

        Event saved = eventRepository.save(event);

        log.info("Event created with id: {}", saved.getId());
        return eventMapper.toDTO(saved);
    }

    @Transactional
    public EventResponseDTO updateEvent(Long id, EventUpdateDTO dto) {
        log.info("Updating event with id: {}", id);

        Event event = eventRepository.findByIdAndStatus(id, EventStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.EVENT_NOT_FOUND,
                        "Active event not found: " + id
                ));

        eventMapper.updateEntity(dto, event);

        return eventMapper.toDTO(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(Long id) {
        log.warn("Archiving (INACTIVATING) event with id: {}", id);

        Event event = eventRepository.findByIdAndStatus(id, EventStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.EVENT_NOT_FOUND,
                        "Active event not found: " + id
                ));

        event.setStatus(EventStatusEnum.INACTIVE);
        eventRepository.save(event);

        log.warn("Event set to INACTIVE: {}", id);
    }
}
