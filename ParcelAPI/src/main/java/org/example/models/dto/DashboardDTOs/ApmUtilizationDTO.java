package org.example.models.dto.DashboardDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApmUtilizationDTO {
    private Long apmId;
    private String apmCode;
    private String name;
    private String city;
    private int capacity;
    private int currentLoad;
    /** Százalékos kihasználtság (0.0–100.0). */
    private double utilizationPercent;
}
