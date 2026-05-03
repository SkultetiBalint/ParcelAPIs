package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryDTO {

    private long totalParcels;
    private long parcelsCreatedToday;
    private long activeParcels;
    private long readyForPickup;
    private long expiredParcels;
    private long activeApms;
    private long fullApms;
    private long activeClients;
    private long unreadNotifications;
    private Map<String, Long> parcelsByStatus;
    private Map<String, Long> parcelsBySize;
    private List<DailyCountDTO> parcelsLast14Days;
    private List<ApmUtilizationDTO> topApmsByUtilization;
    private List<RecentParcelDTO> recentParcels;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyCountDTO {
        private LocalDate date;
        private long count;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApmUtilizationDTO {
        private Long apmId;
        private String apmCode;
        private String name;
        private String city;
        private int capacity;
        private int currentLoad;
        private double utilizationPercent;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecentParcelDTO {
        private Long id;
        private String parcelNumber;
        private String senderEmail;
        private String receiverEmail;
        private String targetApmCode;
        private String currentStatus;
        private String sizeCategory;
        private LocalDateTime createdAt;
    }
}
