package org.example.models.dto.TrackingDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.TrackingEventTypeEnum;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrackingResponseDTO {

    private Long id;
    private Long parcelId;
    private Long apmId;
    private String eventName;
    private TrackingEventTypeEnum eventType;
    private String eventDescription;
    private String createdBy;
    private LocalDateTime eventDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
