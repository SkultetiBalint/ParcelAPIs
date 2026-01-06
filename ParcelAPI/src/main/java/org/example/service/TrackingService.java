package org.example.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exception.NotFoundException;
import org.example.mapper.TrackingMapper;
import org.example.models.dto.TrackingDTOs.TrackingCreateDTO;
import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.models.dto.TrackingDTOs.TrackingUpdateDTO;
import org.example.models.entity.Event;
import org.example.models.entity.Parcel;
import org.example.models.entity.Tracking;
import org.example.models.enums.EventStatusEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.repository.EventRepository;
import org.example.models.repository.ParcelRepository;
import org.example.models.repository.TrackingRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@AllArgsConstructor
public class TrackingService {

    private final TrackingRepository trackingRepository;
    private final EventRepository eventRepository;
    private final ParcelRepository parcelRepository;
    private final TrackingMapper trackingMapper;

    public List<TrackingResponseDTO> getAllTrackings() {
        log.info("Fetching all active trackings");

        return trackingRepository.findAllByDeletedFalse()
                .stream()
                .map(trackingMapper::toDTO)
                .toList();
    }

    public TrackingResponseDTO getTrackingById(Long id) {
        log.info("Fetching tracking with id: {}", id);

        Tracking tracking = trackingRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.TRACKING_NOT_FOUND,
                        "Active tracking not found with id: " + id
                ));

        return trackingMapper.toDTO(tracking);
    }

    @Transactional
    public TrackingResponseDTO createTracking(TrackingCreateDTO dto) {
        log.info("Creating tracking for parcel: {}", dto.getParcelId());

        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(dto.getParcelId())
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.PARCEL_NOT_FOUND,
                        "Active parcel not found: " + dto.getParcelId()
                ));

        Event event = eventRepository.findByIdAndStatus(dto.getEventId(), EventStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.EVENT_NOT_FOUND,
                        "Active event not found: " + dto.getEventId()
                ));

        Tracking tracking = trackingMapper.toEntity(dto);
        tracking.setParcel(parcel);
        tracking.setEvent(event);
        tracking.setEventDate(LocalDateTime.now());
        tracking.setDeleted(false);

        Tracking saved = trackingRepository.save(tracking);

        log.info("Tracking created with id: {}", saved.getId());
        return trackingMapper.toDTO(saved);
    }


    @Transactional
    public TrackingResponseDTO updateTracking(Long id, TrackingUpdateDTO dto) {
        log.info("Updating tracking with id: {}", id);

        Tracking tracking = trackingRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.TRACKING_NOT_FOUND,
                        "Active tracking not found: " + id
                ));

        Parcel newParcel = parcelRepository.findByIdAndDeletedFalse(dto.getParcelId())
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.PARCEL_NOT_FOUND,
                        "Active parcel not found: " + dto.getParcelId()
                ));

        Event newEvent = eventRepository.findByIdAndStatus(
                dto.getEventId(),
                EventStatusEnum.ACTIVE
        ).orElseThrow(() -> new NotFoundException(
                OwnStatusCodeEnum.EVENT_NOT_FOUND,
                "Active event not found: " + dto.getEventId()
        ));

        Event oldEvent = tracking.getEvent();

        tracking.setParcel(newParcel);
        tracking.setEvent(newEvent);

        //Ha nem változik az event, akkor nem frissül az eventDate
        if (oldEvent == null || !oldEvent.getId().equals(newEvent.getId())) {
            tracking.setEventDate(LocalDateTime.now());
        }

        log.info("Tracking updated with id: {}", id);
        return trackingMapper.toDTO(trackingRepository.save(tracking));
    }


    @Transactional
    public void deleteTracking(Long id) {
        log.warn("Soft deleting tracking with id: {}", id);

        Tracking tracking = trackingRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.TRACKING_NOT_FOUND,
                        "Active tracking not found: " + id
                ));

        tracking.setDeleted(true);
        trackingRepository.save(tracking);

        log.warn("Tracking marked as deleted: {}", id);
    }

    //2. Alkalmazás

    public List<TrackingResponseDTO> getTrackingsByParcel(Long parcelId, String sort) {
        Sort.Direction direction =
                sort.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;

        return trackingRepository
                .findAllByParcelIdAndDeletedFalse(parcelId, Sort.by(direction, "eventDate"))
                .stream()
                .map(trackingMapper::toDTO)
                .toList();
    }
}
