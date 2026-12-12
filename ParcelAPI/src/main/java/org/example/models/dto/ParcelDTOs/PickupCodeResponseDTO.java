package org.example.models.dto.ParcelDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PickupCodeResponseDTO {
    private Long parcelId;
    private String parcelNumber;
    private String pickupCode;
    private LocalDateTime pickupDeadline;
    private String apmCode;
    private String apmName;
    private String apmAddress;
}
