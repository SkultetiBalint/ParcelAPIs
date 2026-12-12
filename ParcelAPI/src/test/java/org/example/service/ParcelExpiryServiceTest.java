package org.example.service;

import org.example.models.entity.Apm;
import org.example.models.entity.Parcel;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.NotificationTypeEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.enums.TrackingEventTypeEnum;
import org.example.models.repository.ParcelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.support.TestFixtures.CLOCK;
import static org.example.support.TestFixtures.apm;
import static org.example.support.TestFixtures.parcel;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParcelExpiryServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    @Mock private ParcelRepository parcelRepository;
    @Mock private TrackingService trackingService;
    @Mock private NotificationService notificationService;
    @Mock private AuditLogService auditLogService;

    private ParcelExpiryService service;

    @BeforeEach
    void setUp() {
        service = new ParcelExpiryService(parcelRepository, trackingService, notificationService, auditLogService,
                CLOCK);
    }

    private Parcel ready(long id, Apm apm, LocalDateTime deadline) {
        Parcel parcel = parcel(id, ParcelStatusEnum.READY_FOR_PICKUP, apm);
        parcel.setPickupCode("ABCD2345");
        parcel.setPickupDeadline(deadline);
        return parcel;
    }

    @Test
    void expireOverdueParcels_expiresEachAndReleasesSlots() {
        Apm apm = apm(1L, 10, 2);
        Parcel first = ready(1L, apm, NOW.minusHours(1));
        Parcel second = ready(2L, apm, NOW.minusDays(1));
        when(parcelRepository.findOverdueReadyForPickup(NOW)).thenReturn(List.of(first, second));

        int expired = service.expireOverdueParcels();

        assertThat(expired).isEqualTo(2);
        assertThat(first.getCurrentStatus()).isEqualTo(ParcelStatusEnum.EXPIRED);
        assertThat(second.getCurrentStatus()).isEqualTo(ParcelStatusEnum.EXPIRED);
        assertThat(apm.getCurrentLoad()).isZero();
        verify(trackingService, times(2)).record(any(), eq(TrackingEventTypeEnum.EXPIRED), anyString(),
                eq(AuditLogService.SYSTEM_ACTOR), eq(apm));
        // címzett és feladó is kap értesítést csomagonként
        verify(notificationService, times(4)).createNotification(any(), any(),
                eq(NotificationTypeEnum.PICKUP_EXPIRED), anyString(), anyString());
        verify(auditLogService, times(2)).log(eq(AuditLogService.ENTITY_PARCEL), any(), eq(AuditActionEnum.EXPIRE),
                eq(AuditLogService.SYSTEM_ACTOR), anyString());
    }

    @Test
    void expireOverdueParcels_nothingToDo() {
        when(parcelRepository.findOverdueReadyForPickup(NOW)).thenReturn(List.of());

        assertThat(service.expireOverdueParcels()).isZero();
        verifyNoInteractions(trackingService, notificationService, auditLogService);
    }

    @Test
    void expireIfOverdue_expiresOverdueParcel() {
        Apm apm = apm(1L, 10, 1);
        Parcel parcel = ready(5L, apm, NOW.minusSeconds(1));
        when(parcelRepository.findByIdAndDeletedFalse(5L)).thenReturn(Optional.of(parcel));

        assertThat(service.expireIfOverdue(5L)).isTrue();
        assertThat(parcel.getCurrentStatus()).isEqualTo(ParcelStatusEnum.EXPIRED);
        assertThat(apm.getCurrentLoad()).isZero();
    }

    @Test
    void expireIfOverdue_ignoresParcelWithinDeadline() {
        Parcel parcel = ready(5L, apm(1L, 10, 1), NOW.plusHours(1));
        when(parcelRepository.findByIdAndDeletedFalse(5L)).thenReturn(Optional.of(parcel));

        assertThat(service.expireIfOverdue(5L)).isFalse();
        assertThat(parcel.getCurrentStatus()).isEqualTo(ParcelStatusEnum.READY_FOR_PICKUP);
        verifyNoInteractions(trackingService, notificationService, auditLogService);
    }

    @Test
    void expireIfOverdue_ignoresAlreadyPickedUpParcel() {
        Parcel parcel = parcel(5L, ParcelStatusEnum.PICKED_UP, apm(1L, 10, 0));
        parcel.setPickupDeadline(NOW.minusDays(1));
        when(parcelRepository.findByIdAndDeletedFalse(5L)).thenReturn(Optional.of(parcel));

        assertThat(service.expireIfOverdue(5L)).isFalse();
        assertThat(parcel.getCurrentStatus()).isEqualTo(ParcelStatusEnum.PICKED_UP);
    }
}
