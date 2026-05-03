package org.example.models.dto.ParcelDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.ParcelSizeCategoryEnum;
import org.example.models.enums.ParcelStatusEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelResponseDTO {

    private Long id;
    private String parcelNumber;
    private String senderEmail;
    private String receiverEmail;
    private Long targetApmId;
    private String targetApmCode;
    private ParcelStatusEnum currentStatus;
    private BigDecimal weight;
    private ParcelSizeCategoryEnum sizeCategory;
    private String pickupCode;
    private LocalDateTime pickupDeadline;
    private LocalDateTime deliveredToApmAt;
    private LocalDateTime pickedUpAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
