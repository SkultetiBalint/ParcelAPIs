package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.models.dto.DashboardDTOs.ApmUtilizationDTO;
import org.example.models.dto.DashboardDTOs.DailyCountDTO;
import org.example.models.dto.DashboardDTOs.DashboardSummaryDTO;
import org.example.models.dto.DashboardDTOs.RecentParcelDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Parcel;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.repository.ApmRepository;
import org.example.models.repository.ClientRepository;
import org.example.models.repository.NotificationRepository;
import org.example.models.repository.ParcelRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Aggregált statisztikák a dashboardhoz: a frontend egyetlen API-hívással
 * megkapja az áttekintő oldal összes adatát (ADMIN, OPERATOR).
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int DAYS_IN_TIMELINE = 14;
    private static final int RECENT_PARCEL_LIMIT = 10;
    private static final int TOP_APMS_LIMIT = 5;

    private final ParcelRepository parcelRepository;
    private final ApmRepository apmRepository;
    private final ClientRepository clientRepository;
    private final NotificationRepository notificationRepository;
    private final Clock clock;

    /** Aktív = még nem lezárt életciklusú csomag. */
    private static final Set<ParcelStatusEnum> ACTIVE_STATUSES = Set.of(
            ParcelStatusEnum.REGISTERED, ParcelStatusEnum.IN_TRANSIT,
            ParcelStatusEnum.AT_DEPOT, ParcelStatusEnum.READY_FOR_PICKUP);

    @Transactional(readOnly = true)
    public DashboardSummaryDTO getSummary() {
        long totalParcels = parcelRepository.countByDeletedFalse();
        long readyForPickup = parcelRepository.countByCurrentStatusAndDeletedFalse(ParcelStatusEnum.READY_FOR_PICKUP);
        long expired = parcelRepository.countByCurrentStatusAndDeletedFalse(ParcelStatusEnum.EXPIRED);

        LocalDateTime startOfToday = LocalDate.now(clock).atStartOfDay();
        long parcelsToday = parcelRepository.countByCreatedAtAfterAndDeletedFalse(startOfToday);

        long activeApms = apmRepository.countByActiveTrue();
        long fullApms = apmRepository.countFullActive();
        long activeClients = clientRepository.countByStatus(ClientStatusEnum.ACTIVE);
        long unreadNotifications = notificationRepository.countByReadFalse();

        Map<String, Long> byStatus = mapStatusBuckets(parcelRepository.countGroupedByStatus());
        long active = ACTIVE_STATUSES.stream().mapToLong(s -> byStatus.getOrDefault(s.name(), 0L)).sum();
        Map<String, Long> bySize = mapSimpleBuckets(parcelRepository.countGroupedBySize());

        List<DailyCountDTO> last14Days = buildDailyCounts();

        List<ApmUtilizationDTO> topApms = apmRepository.findAllByActiveTrue().stream()
                .map(this::toUtilization)
                .sorted(Comparator.comparingDouble(ApmUtilizationDTO::getUtilizationPercent).reversed())
                .limit(TOP_APMS_LIMIT)
                .toList();

        List<RecentParcelDTO> recent = parcelRepository.findRecent(PageRequest.of(0, RECENT_PARCEL_LIMIT)).stream()
                .map(this::toRecent)
                .toList();

        return DashboardSummaryDTO.builder()
                .totalParcels(totalParcels)
                .parcelsCreatedToday(parcelsToday)
                .activeParcels(active)
                .readyForPickup(readyForPickup)
                .expiredParcels(expired)
                .activeApms(activeApms)
                .fullApms(fullApms)
                .activeClients(activeClients)
                .unreadNotifications(unreadNotifications)
                .parcelsByStatus(byStatus)
                .parcelsBySize(bySize)
                .parcelsLast14Days(last14Days)
                .topApmsByUtilization(topApms)
                .recentParcels(recent)
                .build();
    }

    private Map<String, Long> mapStatusBuckets(List<Object[]> rows) {
        Map<String, Long> buckets = new HashMap<>();
        for (ParcelStatusEnum status : ParcelStatusEnum.values()) {
            buckets.put(status.name(), 0L);
        }
        for (Object[] row : rows) {
            Object key = row[0];
            String name = (key instanceof Enum<?> e) ? e.name() : String.valueOf(key);
            buckets.put(name, ((Number) row[1]).longValue());
        }
        return buckets;
    }

    private Map<String, Long> mapSimpleBuckets(List<Object[]> rows) {
        Map<String, Long> buckets = new HashMap<>();
        for (Object[] row : rows) {
            Object key = row[0];
            String name = (key instanceof Enum<?> e) ? e.name() : String.valueOf(key);
            buckets.put(name, ((Number) row[1]).longValue());
        }
        return buckets;
    }

    private List<DailyCountDTO> buildDailyCounts() {
        LocalDate today = LocalDate.now(clock);
        LocalDate from = today.minusDays(DAYS_IN_TIMELINE - 1L);
        Map<LocalDate, Long> raw = new HashMap<>();

        for (Object[] row : parcelRepository.countGroupedByDay(from.atStartOfDay())) {
            LocalDate day = toLocalDate(row[0]);
            if (day != null) {
                raw.put(day, ((Number) row[1]).longValue());
            }
        }

        List<DailyCountDTO> series = new ArrayList<>(DAYS_IN_TIMELINE);
        for (int i = 0; i < DAYS_IN_TIMELINE; i++) {
            LocalDate day = from.plusDays(i);
            series.add(DailyCountDTO.builder()
                    .date(day)
                    .count(raw.getOrDefault(day, 0L))
                    .build());
        }
        return series;
    }

    private LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate ld) {
            return ld;
        }
        if (value instanceof Date d) {
            return d.toLocalDate();
        }
        if (value instanceof java.util.Date d) {
            return d.toInstant().atZone(clock.getZone()).toLocalDate();
        }
        return LocalDate.parse(value.toString());
    }

    private ApmUtilizationDTO toUtilization(Apm apm) {
        int capacity = apm.getCapacity() == null ? 0 : apm.getCapacity();
        int load = apm.getCurrentLoad() == null ? 0 : apm.getCurrentLoad();
        double percent = capacity == 0 ? 0.0 : (load * 100.0 / capacity);
        return ApmUtilizationDTO.builder()
                .apmId(apm.getId())
                .apmCode(apm.getApmCode())
                .name(apm.getName())
                .city(apm.getCity())
                .capacity(capacity)
                .currentLoad(load)
                .utilizationPercent(Math.round(percent * 10.0) / 10.0)
                .build();
    }

    private RecentParcelDTO toRecent(Parcel parcel) {
        return RecentParcelDTO.builder()
                .id(parcel.getId())
                .parcelNumber(parcel.getParcelNumber())
                .senderEmail(parcel.getSender() != null ? parcel.getSender().getEmail() : null)
                .receiverEmail(parcel.getReceiver() != null ? parcel.getReceiver().getEmail() : null)
                .targetApmCode(parcel.getTargetApm() != null ? parcel.getTargetApm().getApmCode() : null)
                .currentStatus(parcel.getCurrentStatus() != null ? parcel.getCurrentStatus().name() : null)
                .sizeCategory(parcel.getSizeCategory() != null ? parcel.getSizeCategory().name() : null)
                .createdAt(parcel.getCreatedAt())
                .build();
    }
}
