package org.example.models.dto.ClientDTOs;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TopSenderDTO {

    private String clientName;
    private Long parcelCount;
}
