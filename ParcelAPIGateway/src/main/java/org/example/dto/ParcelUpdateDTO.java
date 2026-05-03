package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelUpdateDTO {
    private Long id;
    private String parcelNumber;
    private String senderEmail;
    private String receiverEmail;
    private Long targetApmId;
    private BigDecimal weight;
    private String sizeCategory;
}
