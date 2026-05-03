package org.example.models.dto.NotificationDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.NotificationChannelEnum;
import org.example.models.enums.NotificationTypeEnum;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponseDTO {
    private Long id;
    private Long clientId;
    private Long parcelId;
    private NotificationChannelEnum channel;
    private NotificationTypeEnum type;
    private String title;
    private String message;
    private boolean read;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
}
