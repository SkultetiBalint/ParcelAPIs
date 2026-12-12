package org.example.service;

import org.example.models.dto.DashboardDTOs.DailyCountDTO;
import org.example.models.dto.DashboardDTOs.DashboardSummaryDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Parcel;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.ParcelSizeCategoryEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.repository.ApmRepository;
import org.example.models.repository.ClientRepository;
import org.example.models.repository.NotificationRepository;
import org.example.models.repository.ParcelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.support.TestFixtures.CLOCK;
import static org.example.support.TestFixtures.apm;
import static org.example.support.TestFixtures.parcel;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final LocalDate TODAY = LocalDate.now(CLOCK);

    @Mock private ParcelRepository parcelRepository;
    @Mock private ApmRepository apmRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private NotificationRepository notificationRepository;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(parcelRepository, apmRepository, clientRepository,
                notificationRepository, CLOCK);
    }

    @Test
    void getSummary_aggregatesAllRequiredFields() {
        Apm half = apm(1L, 10, 5);
        Apm full = apm(2L, 4, 4);
        Parcel recent = parcel(1L, ParcelStatusEnum.READY_FOR_PICKUP, half);
        recent.setCreatedAt(LocalDateTime.now(CLOCK));

        when(parcelRepository.countByDeletedFalse()).thenReturn(50L);
        when(parcelRepository.countByCurrentStatusAndDeletedFalse(ParcelStatusEnum.READY_FOR_PICKUP)).thenReturn(7L);
        when(parcelRepository.countByCurrentStatusAndDeletedFalse(ParcelStatusEnum.EXPIRED)).thenReturn(2L);
        when(parcelRepository.countByCreatedAtAfterAndDeletedFalse(TODAY.atStartOfDay())).thenReturn(3L);
        when(parcelRepository.countGroupedByStatus()).thenReturn(List.of(
                new Object[]{ParcelStatusEnum.REGISTERED, 10L},
                new Object[]{ParcelStatusEnum.IN_TRANSIT, 8L},
                new Object[]{ParcelStatusEnum.AT_DEPOT, 6L},
                new Object[]{ParcelStatusEnum.READY_FOR_PICKUP, 7L},
                new Object[]{ParcelStatusEnum.PICKED_UP, 15L},
                new Object[]{ParcelStatusEnum.EXPIRED, 2L},
                new Object[]{ParcelStatusEnum.RETURNED, 2L}));
        when(parcelRepository.countGroupedBySize()).thenReturn(List.<Object[]>of(
                new Object[]{ParcelSizeCategoryEnum.SMALL, 30L}));
        when(parcelRepository.countGroupedByDay(TODAY.minusDays(13).atStartOfDay())).thenReturn(List.<Object[]>of(
                new Object[]{Date.valueOf(TODAY), 3L},
                new Object[]{TODAY.minusDays(1), 4L}));
        when(parcelRepository.findRecent(any(Pageable.class))).thenReturn(List.of(recent));
        when(apmRepository.countByActiveTrue()).thenReturn(2L);
        when(apmRepository.countFullActive()).thenReturn(1L);
        when(apmRepository.findAllByActiveTrue()).thenReturn(List.of(half, full));
        when(clientRepository.countByStatus(ClientStatusEnum.ACTIVE)).thenReturn(12L);
        when(notificationRepository.countByReadFalse()).thenReturn(8L);

        DashboardSummaryDTO summary = dashboardService.getSummary();

        assertThat(summary.getTotalParcels()).isEqualTo(50);
        assertThat(summary.getReadyForPickup()).isEqualTo(7);
        assertThat(summary.getExpiredParcels()).isEqualTo(2);
        // aktív = REGISTERED + IN_TRANSIT + AT_DEPOT + READY_FOR_PICKUP
        assertThat(summary.getActiveParcels()).isEqualTo(10 + 8 + 6 + 7);
        assertThat(summary.getParcelsCreatedToday()).isEqualTo(3);
        assertThat(summary.getActiveApms()).isEqualTo(2);
        assertThat(summary.getFullApms()).isEqualTo(1);
        assertThat(summary.getActiveClients()).isEqualTo(12);
        assertThat(summary.getUnreadNotifications()).isEqualTo(8);
        assertThat(summary.getParcelsByStatus()).containsEntry("PICKED_UP", 15L).hasSize(7);
        assertThat(summary.getParcelsBySize()).containsEntry("SMALL", 30L);

        List<DailyCountDTO> days = summary.getParcelsLast14Days();
        assertThat(days).hasSize(14);
        assertThat(days.get(0).getDate()).isEqualTo(TODAY.minusDays(13));
        assertThat(days.get(13).getDate()).isEqualTo(TODAY);
        assertThat(days.get(13).getCount()).isEqualTo(3);
        assertThat(days.get(12).getCount()).isEqualTo(4);
        assertThat(days.get(0).getCount()).isZero();

        assertThat(summary.getTopApmsByUtilization()).extracting("apmCode").containsExactly("APM-T2", "APM-T1");
        assertThat(summary.getTopApmsByUtilization().get(0).getUtilizationPercent()).isEqualTo(100.0);
        assertThat(summary.getTopApmsByUtilization().get(1).getUtilizationPercent()).isEqualTo(50.0);
        assertThat(summary.getRecentParcels()).singleElement()
                .satisfies(r -> assertThat(r.getParcelNumber()).isEqualTo("PCL-T1"));
    }

    @Test
    void getSummary_emptyDatabase_returnsZeroFilledSeries() {
        when(parcelRepository.countGroupedByStatus()).thenReturn(List.of());
        when(parcelRepository.countGroupedBySize()).thenReturn(List.of());
        when(parcelRepository.countGroupedByDay(any())).thenReturn(List.of());
        when(parcelRepository.findRecent(any(Pageable.class))).thenReturn(List.of());
        when(apmRepository.findAllByActiveTrue()).thenReturn(List.of());

        DashboardSummaryDTO summary = dashboardService.getSummary();

        assertThat(summary.getTotalParcels()).isZero();
        assertThat(summary.getActiveParcels()).isZero();
        assertThat(summary.getParcelsByStatus()).hasSize(ParcelStatusEnum.values().length).containsValue(0L);
        assertThat(summary.getParcelsLast14Days()).hasSize(14).allSatisfy(d -> assertThat(d.getCount()).isZero());
        assertThat(summary.getRecentParcels()).isEmpty();
    }
}
