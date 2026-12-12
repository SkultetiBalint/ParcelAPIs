package org.example.models.dto.ClientDTOs;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TopSenderDTO {
    private String clientName;
    private Long parcelCount;
}
