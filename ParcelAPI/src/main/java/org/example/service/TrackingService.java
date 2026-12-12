package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.mapper.TrackingMapper;
import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Parcel;
import org.example.models.entity.Tracking;
import org.example.models.enums.TrackingEventTypeEnum;
import org.example.models.repository.TrackingRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Nyomkövetési események rögzítése (csak hozzáfűzés) és listázása.
 */
@Service
@RequiredArgsConstructor
public class TrackingService {

    private final TrackingRepository trackingRepository;
    private final TrackingMapper trackingMapper;
    private final Clock clock;

    @Transactional
    public void record(Parcel parcel, TrackingEventTypeEnum eventType, String description,
                       String createdBy, Apm apm) {
        Tracking tracking = new Tracking();
        tracking.setParcel(parcel);
        tracking.setApm(apm);
        tracking.setEventType(eventType);
        tracking.setEventDescription(description);
        tracking.setCreatedBy(createdBy);
        tracking.setEventDate(LocalDateTime.now(clock));
        trackingRepository.save(tracking);
    }

    @Transactional(readOnly = true)
    public List<TrackingResponseDTO> getForParcel(Long parcelId, boolean descending) {
        Sort sort = Sort.by(descending ? Sort.Direction.DESC : Sort.Direction.ASC, "eventDate", "id");
        return trackingRepository.findAllByParcelId(parcelId, sort)
                .stream()
                .map(trackingMapper::toDTO)
                .toList();
    }
}
