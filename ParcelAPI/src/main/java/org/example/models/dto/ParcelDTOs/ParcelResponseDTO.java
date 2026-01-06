package org.example.models.dto.ParcelDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelResponseDTO {

    private Long id;
    private String parcelNumber;
    private String senderEmail;
    private String receiverEmail;


}
