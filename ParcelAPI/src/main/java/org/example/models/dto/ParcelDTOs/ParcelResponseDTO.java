package org.example.models.dto.ParcelDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.ParcelSizeCategoryEnum;
import org.example.models.enums.ParcelStatusEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Csomag nézet. Az átvételi kódot szándékosan NEM tartalmazza: azt csak a címzett
 * kérheti le külön végponton (GET /api/v1/parcels/{id}/pickup-code).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelResponseDTO {
    private Long id;
    private String parcelNumber;
    private Long senderId;
    private String senderEmail;
    private String senderName;
    private Long receiverId;
    private String receiverEmail;
    private String receiverName;
    private Long targetApmId;
    private String targetApmCode;
    private String targetApmName;
    private ParcelStatusEnum currentStatus;
    private BigDecimal weight;
    private ParcelSizeCategoryEnum sizeCategory;
    private LocalDateTime pickupDeadline;
    private LocalDateTime deliveredToApmAt;
    private LocalDateTime pickedUpAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
