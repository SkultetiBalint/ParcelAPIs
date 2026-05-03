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
public class NotificationResponseDTO {
    private Long id;
    private Long clientId;
    private Long parcelId;
    private String channel;
    private String type;
    private String title;
    private String message;
    private boolean read;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
}
