package org.example.models.dto.DashboardDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecentParcelDTO {
    private Long id;
    private String parcelNumber;
    private String senderEmail;
    private String receiverEmail;
    private String targetApmCode;
    private String currentStatus;
    private String sizeCategory;
    private LocalDateTime createdAt;
}
