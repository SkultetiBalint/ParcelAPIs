package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private String eventType;
    private String eventDescription;
    private String createdBy;
    private LocalDateTime eventDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
