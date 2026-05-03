package org.example.service;

import org.example.models.dto.DashboardDTOs.DashboardSummaryDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Client;
import org.example.models.entity.Parcel;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.repository.ApmRepository;
import org.example.models.repository.ClientRepository;
import org.example.models.repository.NotificationRepository;
import org.example.models.repository.ParcelRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock private ParcelRepository parcelRepository;
    @Mock private ApmRepository apmRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private NotificationRepository notificationRepository;

    @InjectMocks private DashboardService dashboardService;

    @Test
    void getSummary_aggregatesAllRequiredFields() {
        Apm apm = new Apm();
        apm.setId(1L);
        apm.setApmCode("APM-A");
        apm.setName("A");
        apm.setCity("BP");
        apm.setCapacity(10);
        apm.setCurrentLoad(5);
        apm.setActive(true);

        Parcel p = new Parcel();
        p.setId(1L);
        p.setParcelNumber("PCL-1");
        p.setCurrentStatus(ParcelStatusEnum.READY_FOR_PICKUP);
        p.setSender(new Client() {{ setEmail("s@s"); }});
        p.setReceiver(new Client() {{ setEmail("r@r"); }});
        p.setTargetApm(apm);
        p.setCreatedAt(LocalDateTime.now());

        when(parcelRepository.countByDeletedFalse()).thenReturn(50L);
        when(parcelRepository.countByCurrentStatusAndDeletedFalse(ParcelStatusEnum.READY_FOR_PICKUP)).thenReturn(7L);
        when(parcelRepository.countByCurrentStatusAndDeletedFalse(ParcelStatusEnum.EXPIRED)).thenReturn(2L);
        when(parcelRepository.countByCurrentStatusAndDeletedFalse(ParcelStatusEnum.PICKED_UP)).thenReturn(15L);
        when(parcelRepository.countByCreatedAtAfterAndDeletedFalse(any())).thenReturn(3L);
        when(parcelRepository.countGroupedByStatus()).thenReturn(Collections.emptyList());
        when(parcelRepository.countGroupedBySize()).thenReturn(Collections.emptyList());
        when(parcelRepository.countGroupedByDay(any())).thenReturn(Collections.emptyList());
        when(parcelRepository.findRecent(any(Pageable.class))).thenReturn(List.of(p));

        when(apmRepository.countByActiveTrue()).thenReturn(4L);
        when(apmRepository.countFullActive()).thenReturn(1L);
        when(apmRepository.findAllByActiveTrue()).thenReturn(List.of(apm));

        when(clientRepository.countByStatus(ClientStatusEnum.ACTIVE)).thenReturn(12L);
        when(notificationRepository.countByReadFalse()).thenReturn(8L);

        DashboardSummaryDTO summary = dashboardService.getSummary();

        assertThat(summary.getTotalParcels()).isEqualTo(50);
        assertThat(summary.getReadyForPickup()).isEqualTo(7);
        assertThat(summary.getExpiredParcels()).isEqualTo(2);
        assertThat(summary.getActiveParcels()).isEqualTo(50 - 2 - 15);
        assertThat(summary.getActiveApms()).isEqualTo(4);
        assertThat(summary.getFullApms()).isEqualTo(1);
        assertThat(summary.getActiveClients()).isEqualTo(12);
        assertThat(summary.getUnreadNotifications()).isEqualTo(8);
        assertThat(summary.getParcelsCreatedToday()).isEqualTo(3);
        assertThat(summary.getParcelsLast14Days()).hasSize(14);
        assertThat(summary.getTopApmsByUtilization()).hasSize(1);
        assertThat(summary.getTopApmsByUtilization().get(0).getUtilizationPercent()).isEqualTo(50.0);
        assertThat(summary.getRecentParcels()).hasSize(1);
        assertThat(summary.getRecentParcels().get(0).getParcelNumber()).isEqualTo("PCL-1");
    }
}
