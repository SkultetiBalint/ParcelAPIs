package org.example.models.dto.ApmDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApmResponseDTO {
    private Long id;
    private String apmCode;
    private String name;
    private String address;
    private String zipcode;
    private String city;
    private Integer capacity;
    private Integer currentLoad;
    private boolean active;
}
