package org.example.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exception.NotFoundException;
import org.example.mapper.TrackingMapper;
import org.example.models.dto.TrackingDTOs.TrackingCreateDTO;
import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.models.dto.TrackingDTOs.TrackingUpdateDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Event;
import org.example.models.entity.Parcel;
import org.example.models.entity.Tracking;
import org.example.models.enums.EventStatusEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.enums.TrackingEventTypeEnum;
import org.example.models.repository.ApmRepository;
import org.example.models.repository.EventRepository;
import org.example.models.repository.ParcelRepository;
import org.example.models.repository.TrackingRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class TrackingService {

    private final TrackingRepository trackingRepository;
    private final EventRepository eventRepository;
    private final ParcelRepository parcelRepository;
    private final ApmRepository apmRepository;
    private final TrackingMapper trackingMapper;

    public List<TrackingResponseDTO> getAllTrackings() {
        return trackingRepository.findAllByDeletedFalse()
                .stream()
                .map(trackingMapper::toDTO)
                .toList();
    }

    public TrackingResponseDTO getTrackingById(Long id) {
        Tracking tracking = trackingRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.TRACKING_NOT_FOUND,
                        "Active tracking not found with id: " + id
                ));

        return trackingMapper.toDTO(tracking);
    }

    @Transactional
    public TrackingResponseDTO createTracking(TrackingCreateDTO dto) {
        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(dto.getParcelId())
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.PARCEL_NOT_FOUND,
                        "Active parcel not found: " + dto.getParcelId()
                ));

        Event event = resolveEvent(dto.getEventId());
        Apm apm = resolveApm(dto.getApmId());

        Tracking tracking = trackingMapper.toEntity(dto);
        tracking.setParcel(parcel);
        tracking.setEvent(event);
        tracking.setApm(apm);
        tracking.setEventDate(LocalDateTime.now());
        tracking.setDeleted(false);

        return trackingMapper.toDTO(trackingRepository.save(tracking));
    }

    @Transactional
    public TrackingResponseDTO updateTracking(Long id, TrackingUpdateDTO dto) {
        Tracking tracking = trackingRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.TRACKING_NOT_FOUND,
                        "Active tracking not found: " + id
                ));

        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(dto.getParcelId())
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.PARCEL_NOT_FOUND,
                        "Active parcel not found: " + dto.getParcelId()
                ));

        tracking.setParcel(parcel);
        tracking.setEvent(resolveEvent(dto.getEventId()));
        tracking.setApm(resolveApm(dto.getApmId()));
        tracking.setEventType(dto.getEventType());
        tracking.setEventDescription(dto.getEventDescription());
        tracking.setCreatedBy(dto.getCreatedBy());
        tracking.setEventDate(LocalDateTime.now());

        return trackingMapper.toDTO(trackingRepository.save(tracking));
    }

    @Transactional
    public void deleteTracking(Long id) {
        Tracking tracking = trackingRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.TRACKING_NOT_FOUND,
                        "Active tracking not found: " + id
                ));

        tracking.setDeleted(true);
        trackingRepository.save(tracking);
    }

    public List<TrackingResponseDTO> getTrackingsByParcel(Long parcelId, String sort) {
        Sort.Direction direction = sort.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;

        return trackingRepository.findAllByParcelIdAndDeletedFalse(parcelId, Sort.by(direction, "eventDate"))
                .stream()
                .map(trackingMapper::toDTO)
                .toList();
    }

    @Transactional
    public void createSystemTracking(
            Parcel parcel,
            TrackingEventTypeEnum eventType,
            String description,
            String createdBy,
            Apm apm
    ) {
        Tracking tracking = new Tracking();
        tracking.setParcel(parcel);
        tracking.setApm(apm);
        tracking.setEventType(eventType);
        tracking.setEventDescription(description);
        tracking.setCreatedBy(createdBy);
        tracking.setEventDate(LocalDateTime.now());
        tracking.setDeleted(false);
        trackingRepository.save(tracking);
        log.info("Tracking event '{}' recorded for parcel {}", eventType, parcel.getParcelNumber());
    }

    private Event resolveEvent(Long eventId) {
        if (eventId == null) {
            return null;
        }

        return eventRepository.findByIdAndStatus(eventId, EventStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.EVENT_NOT_FOUND,
                        "Active event not found: " + eventId
                ));
    }

    private Apm resolveApm(Long apmId) {
        if (apmId == null) {
            return null;
        }

        return apmRepository.findById(apmId)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.APM_NOT_FOUND,
                        "APM not found: " + apmId
                ));
    }
}
