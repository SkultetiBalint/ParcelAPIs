package org.example.models.dto.DashboardDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Dashboard összefoglaló: a frontend egyetlen kéréssel megkapja a fő statisztikákat.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryDTO {

    /** Összes csomag (nem törölt). */
    private long totalParcels;

    /** Mai napon létrehozott csomagok. */
    private long parcelsCreatedToday;

    /** Aktív (nem lejárt és nem átvett) csomagok. */
    private long activeParcels;

    /** Átvételre váró csomagok (READY_FOR_PICKUP). */
    private long readyForPickup;

    /** Lejárt csomagok (EXPIRED). */
    private long expiredParcels;

    /** Aktív automaták. */
    private long activeApms;

    /** Telített automaták (currentLoad >= capacity). */
    private long fullApms;

    /** Aktív ügyfelek. */
    private long activeClients;

    /** Olvasatlan értesítések száma (összes ügyfél). */
    private long unreadNotifications;

    /** Csomagok megoszlása státusz szerint. */
    private Map<String, Long> parcelsByStatus;

    /** Csomagok megoszlása méret szerint. */
    private Map<String, Long> parcelsBySize;

    /** Utolsó 14 nap csomag létrehozása napi bontásban (ISO date -> count). */
    private List<DailyCountDTO> parcelsLast14Days;

    /** Top 5 leg-kihasználtabb automata. */
    private List<ApmUtilizationDTO> topApmsByUtilization;

    /** Legutóbbi 10 csomag (legfrissebb előbb). */
    private List<RecentParcelDTO> recentParcels;
}
