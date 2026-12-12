package org.example.service;

import org.example.config.ParcelProperties;
import org.example.exception.BadRequestException;
import org.example.exception.ConflictException;
import org.example.exception.NotFoundException;
import org.example.mapper.ParcelMapperImpl;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelDeliverToApmDTO;
import org.example.models.dto.ParcelDTOs.ParcelPickupDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelStatusChangeDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.models.dto.ParcelDTOs.PickupCodeResponseDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Parcel;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.NotificationTypeEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.enums.ParcelSizeCategoryEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.enums.TrackingEventTypeEnum;
import org.example.models.repository.ApmRepository;
import org.example.models.repository.ClientRepository;
import org.example.models.repository.ParcelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.example.support.TestFixtures.CLOCK;
import static org.example.support.TestFixtures.OTHER_CLIENT_ID;
import static org.example.support.TestFixtures.RECEIVER_ID;
import static org.example.support.TestFixtures.SENDER_ID;
import static org.example.support.TestFixtures.admin;
import static org.example.support.TestFixtures.apm;
import static org.example.support.TestFixtures.client;
import static org.example.support.TestFixtures.clientUser;
import static org.example.support.TestFixtures.operator;
import static org.example.support.TestFixtures.parcel;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParcelServiceTest {

    private static final Duration PICKUP_WINDOW = Duration.ofDays(3);
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    @Mock private ParcelRepository parcelRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private ApmRepository apmRepository;
    @Mock private TrackingService trackingService;
    @Mock private NotificationService notificationService;
    @Mock private AuditLogService auditLogService;
    @Mock private ParcelExpiryService parcelExpiryService;
    @Mock private PickupCodeGenerator pickupCodeGenerator;

    private ParcelService service;

    @BeforeEach
    void setUp() {
        service = new ParcelService(parcelRepository, clientRepository, apmRepository, new ParcelMapperImpl(),
                trackingService, notificationService, auditLogService, parcelExpiryService, pickupCodeGenerator,
                new ParcelProperties(PICKUP_WINDOW, 60_000), CLOCK);
    }

    private Parcel stored(ParcelStatusEnum status, Apm apm) {
        Parcel parcel = parcel(10L, status, apm);
        when(parcelRepository.findByIdAndDeletedFalse(10L)).thenReturn(Optional.of(parcel));
        return parcel;
    }

    private Parcel readyParcel(Apm apm) {
        Parcel parcel = stored(ParcelStatusEnum.READY_FOR_PICKUP, apm);
        parcel.setPickupCode("K7M2Q9XA");
        parcel.setDeliveredToApmAt(NOW.minusDays(1));
        parcel.setPickupDeadline(NOW.plusDays(2));
        return parcel;
    }

    @Nested
    class CreateParcel {

        private ParcelCreateDTO dto(String sender, String receiver) {
            return ParcelCreateDTO.builder()
                    .parcelNumber("PCL-NEW001")
                    .senderEmail(sender)
                    .receiverEmail(receiver)
                    .targetApmId(5L)
                    .weight(new BigDecimal("2.40"))
                    .sizeCategory(ParcelSizeCategoryEnum.MEDIUM)
                    .build();
        }

        @Test
        void createsRegisteredParcel_withTrackingNotificationAndAudit() {
            Apm apm = apm(5L, 10, 0);
            when(parcelRepository.existsByParcelNumber("PCL-NEW001")).thenReturn(false);
            when(clientRepository.findByEmailAndStatus("sender@example.hu", ClientStatusEnum.ACTIVE))
                    .thenReturn(Optional.of(client(SENDER_ID, "sender@example.hu")));
            when(clientRepository.findByEmailAndStatus("receiver@example.hu", ClientStatusEnum.ACTIVE))
                    .thenReturn(Optional.of(client(RECEIVER_ID, "receiver@example.hu")));
            when(apmRepository.findByIdAndActiveTrue(5L)).thenReturn(Optional.of(apm));
            when(parcelRepository.save(any(Parcel.class))).thenAnswer(inv -> {
                Parcel p = inv.getArgument(0);
                p.setId(77L);
                return p;
            });

            ParcelResponseDTO result = service.createParcel(dto(" Sender@Example.hu ", "RECEIVER@example.hu"), operator());

            assertThat(result.getId()).isEqualTo(77L);
            assertThat(result.getCurrentStatus()).isEqualTo(ParcelStatusEnum.REGISTERED);
            assertThat(result.getSenderEmail()).isEqualTo("sender@example.hu");
            assertThat(result.getTargetApmCode()).isEqualTo(apm.getApmCode());
            verify(trackingService).record(any(Parcel.class), eq(TrackingEventTypeEnum.PARCEL_CREATED),
                    anyString(), eq("operator"), eq(apm));
            verify(notificationService).createNotification(any(), any(), eq(NotificationTypeEnum.PARCEL_CREATED),
                    anyString(), anyString());
            verify(auditLogService).log(eq(AuditLogService.ENTITY_PARCEL), eq(77L), eq(AuditActionEnum.CREATE),
                    eq("operator"), anyString());
        }

        @Test
        void rejectsSameSenderAndReceiver() {
            assertThatThrownBy(() -> service.createParcel(dto("a@example.hu", "A@example.hu"), admin()))
                    .isInstanceOf(BadRequestException.class);
            verifyNoInteractions(clientRepository);
        }

        @Test
        void rejectsDuplicateParcelNumber() {
            when(parcelRepository.existsByParcelNumber("PCL-NEW001")).thenReturn(true);

            assertThatThrownBy(() -> service.createParcel(dto("a@example.hu", "b@example.hu"), admin()))
                    .isInstanceOf(ConflictException.class);
        }

        @Test
        void rejectsInactiveOrUnknownApm() {
            when(parcelRepository.existsByParcelNumber(anyString())).thenReturn(false);
            when(clientRepository.findByEmailAndStatus(anyString(), eq(ClientStatusEnum.ACTIVE)))
                    .thenReturn(Optional.of(client(SENDER_ID, "a@example.hu")));
            when(apmRepository.findByIdAndActiveTrue(5L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.createParcel(dto("a@example.hu", "b@example.hu"), admin()))
                    .isInstanceOf(NotFoundException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.APM_NOT_FOUND);
        }

        @Test
        void rejectsUnknownReceiver() {
            when(parcelRepository.existsByParcelNumber(anyString())).thenReturn(false);
            when(clientRepository.findByEmailAndStatus("a@example.hu", ClientStatusEnum.ACTIVE))
                    .thenReturn(Optional.of(client(SENDER_ID, "a@example.hu")));
            when(clientRepository.findByEmailAndStatus("b@example.hu", ClientStatusEnum.ACTIVE))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.createParcel(dto("a@example.hu", "b@example.hu"), admin()))
                    .isInstanceOf(NotFoundException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.CLIENT_NOT_FOUND);
        }
    }

    @Nested
    class Visibility {

        @Test
        void clientSeesOnlyOwnParcelsInList() {
            when(parcelRepository.findAllForClient(RECEIVER_ID)).thenReturn(List.of(parcel(1L,
                    ParcelStatusEnum.REGISTERED, apm(1L, 5, 0))));

            assertThat(service.getParcels(clientUser(RECEIVER_ID))).hasSize(1);
            verify(parcelRepository, never()).findAllByDeletedFalseOrderByCreatedAtDesc();
        }

        @Test
        void staffSeesAllParcels() {
            when(parcelRepository.findAllByDeletedFalseOrderByCreatedAtDesc()).thenReturn(List.of());

            assertThat(service.getParcels(operator())).isEmpty();
            verify(parcelRepository, never()).findAllForClient(any());
        }

        @Test
        void foreignClientGetsNotFound() {
            stored(ParcelStatusEnum.REGISTERED, apm(1L, 5, 0));

            assertThatThrownBy(() -> service.getParcel(10L, clientUser(OTHER_CLIENT_ID)))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        void senderAndReceiverCanSeeParcel() {
            stored(ParcelStatusEnum.REGISTERED, apm(1L, 5, 0));

            assertThat(service.getParcel(10L, clientUser(SENDER_ID)).getId()).isEqualTo(10L);
            assertThat(service.getParcel(10L, clientUser(RECEIVER_ID)).getId()).isEqualTo(10L);
        }

        @Test
        void responseNeverContainsPickupCode() {
            readyParcel(apm(1L, 5, 1));

            ParcelResponseDTO dto = service.getParcel(10L, admin());

            assertThat(dto).hasNoNullFieldsOrPropertiesExcept("pickedUpAt", "createdAt", "updatedAt");
            assertThat(dto.toString()).doesNotContain("K7M2Q9XA");
        }
    }

    @Nested
    class PickupCode {

        @Test
        void receiverGetsCodeWhenReady() {
            readyParcel(apm(1L, 5, 1));

            PickupCodeResponseDTO dto = service.getPickupCode(10L, clientUser(RECEIVER_ID));

            assertThat(dto.getPickupCode()).isEqualTo("K7M2Q9XA");
            assertThat(dto.getApmCode()).isEqualTo("APM-T1");
        }

        @Test
        void senderCannotGetCode() {
            readyParcel(apm(1L, 5, 1));

            assertThatThrownBy(() -> service.getPickupCode(10L, clientUser(SENDER_ID)))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        void noCodeBeforeDelivery() {
            stored(ParcelStatusEnum.IN_TRANSIT, apm(1L, 5, 0));

            assertThatThrownBy(() -> service.getPickupCode(10L, clientUser(RECEIVER_ID)))
                    .isInstanceOf(BadRequestException.class);
        }
    }

    @Nested
    class TransportStatus {

        @Test
        void registeredToInTransit() {
            stored(ParcelStatusEnum.REGISTERED, apm(1L, 5, 0));

            ParcelResponseDTO dto = service.changeTransportStatus(10L,
                    new ParcelStatusChangeDTO(ParcelStatusEnum.IN_TRANSIT), operator());

            assertThat(dto.getCurrentStatus()).isEqualTo(ParcelStatusEnum.IN_TRANSIT);
            verify(trackingService).record(any(), eq(TrackingEventTypeEnum.IN_TRANSIT), anyString(),
                    eq("operator"), isNull());
            verify(auditLogService).log(anyString(), eq(10L), eq(AuditActionEnum.STATUS_CHANGE), eq("operator"),
                    anyString());
        }

        @Test
        void onlyTransportStatusesAllowedOnThisEndpoint() {
            assertThatThrownBy(() -> service.changeTransportStatus(10L,
                    new ParcelStatusChangeDTO(ParcelStatusEnum.PICKED_UP), operator()))
                    .isInstanceOf(BadRequestException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION);
            verifyNoInteractions(parcelRepository);
        }

        @Test
        void backwardsTransitionRejected() {
            stored(ParcelStatusEnum.AT_DEPOT, apm(1L, 5, 0));

            assertThatThrownBy(() -> service.changeTransportStatus(10L,
                    new ParcelStatusChangeDTO(ParcelStatusEnum.IN_TRANSIT), operator()))
                    .isInstanceOf(BadRequestException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION);
        }
    }

    @Nested
    class DeliverToApm {

        @Test
        void occupiesSlotGeneratesCodeAndDeadline() {
            Parcel parcel = stored(ParcelStatusEnum.AT_DEPOT, apm(1L, 5, 0));
            Apm target = apm(2L, 5, 4);
            when(apmRepository.findByIdAndActiveTrue(2L)).thenReturn(Optional.of(target));
            when(pickupCodeGenerator.generate()).thenReturn("ABCD2345");

            ParcelResponseDTO dto = service.deliverParcelToApm(10L, new ParcelDeliverToApmDTO(2L), operator());

            assertThat(dto.getCurrentStatus()).isEqualTo(ParcelStatusEnum.READY_FOR_PICKUP);
            assertThat(dto.getTargetApmId()).isEqualTo(2L);
            assertThat(target.getCurrentLoad()).isEqualTo(5);
            assertThat(parcel.getPickupCode()).isEqualTo("ABCD2345");
            assertThat(parcel.getDeliveredToApmAt()).isEqualTo(NOW);
            assertThat(parcel.getPickupDeadline()).isEqualTo(NOW.plus(PICKUP_WINDOW));
            verify(notificationService).createNotification(eq(parcel.getReceiver()), eq(parcel),
                    eq(NotificationTypeEnum.PARCEL_READY_FOR_PICKUP), anyString(), anyString());
        }

        @Test
        void fullApmRejected() {
            stored(ParcelStatusEnum.AT_DEPOT, apm(1L, 5, 0));
            when(apmRepository.findByIdAndActiveTrue(2L)).thenReturn(Optional.of(apm(2L, 3, 3)));

            assertThatThrownBy(() -> service.deliverParcelToApm(10L, new ParcelDeliverToApmDTO(2L), operator()))
                    .isInstanceOf(BadRequestException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.APM_CAPACITY_FULL);
            verifyNoInteractions(pickupCodeGenerator);
        }

        @Test
        void alreadyDeliveredParcelRejected() {
            readyParcel(apm(1L, 5, 1));

            assertThatThrownBy(() -> service.deliverParcelToApm(10L, new ParcelDeliverToApmDTO(1L), operator()))
                    .isInstanceOf(BadRequestException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION);
        }
    }

    @Nested
    class Pickup {

        @Test
        void receiverPicksUpWithCorrectCode_caseInsensitive() {
            Apm apm = apm(1L, 5, 3);
            Parcel parcel = readyParcel(apm);

            ParcelResponseDTO dto = service.pickupParcel(10L, new ParcelPickupDTO("k7m2q9xa"),
                    clientUser(RECEIVER_ID));

            assertThat(dto.getCurrentStatus()).isEqualTo(ParcelStatusEnum.PICKED_UP);
            assertThat(parcel.getPickedUpAt()).isEqualTo(NOW);
            assertThat(apm.getCurrentLoad()).isEqualTo(2);
            verify(notificationService).createNotification(eq(parcel.getSender()), eq(parcel),
                    eq(NotificationTypeEnum.PICKUP_CONFIRMED), anyString(), anyString());
            verify(auditLogService).log(anyString(), eq(10L), eq(AuditActionEnum.PICKUP), eq("client2"), anyString());
        }

        @Test
        void wrongCodeRejected_andNothingChanges() {
            Apm apm = apm(1L, 5, 3);
            Parcel parcel = readyParcel(apm);

            assertThatThrownBy(() -> service.pickupParcel(10L, new ParcelPickupDTO("WRONG123"), operator()))
                    .isInstanceOf(BadRequestException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.INVALID_PICKUP_CODE);
            assertThat(parcel.getCurrentStatus()).isEqualTo(ParcelStatusEnum.READY_FOR_PICKUP);
            assertThat(apm.getCurrentLoad()).isEqualTo(3);
        }

        @Test
        void senderCannotPickUp() {
            readyParcel(apm(1L, 5, 1));

            assertThatThrownBy(() -> service.pickupParcel(10L, new ParcelPickupDTO("K7M2Q9XA"),
                    clientUser(SENDER_ID)))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        void overdueParcelIsExpiredInSeparateTransaction() {
            Parcel parcel = readyParcel(apm(1L, 5, 1));
            parcel.setPickupDeadline(NOW.minusMinutes(1));

            assertThatThrownBy(() -> service.pickupParcel(10L, new ParcelPickupDTO("K7M2Q9XA"),
                    clientUser(RECEIVER_ID)))
                    .isInstanceOf(BadRequestException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.PICKUP_DEADLINE_EXPIRED);
            verify(parcelExpiryService).expireIfOverdue(10L);
        }

        @Test
        void notReadyParcelRejected() {
            stored(ParcelStatusEnum.IN_TRANSIT, apm(1L, 5, 0));

            assertThatThrownBy(() -> service.pickupParcel(10L, new ParcelPickupDTO("K7M2Q9XA"), operator()))
                    .isInstanceOf(BadRequestException.class)
                    .extracting("errorCode").isEqualTo(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION);
        }
    }

    @Nested
    class ReturnUpdateDelete {

        @Test
        void expiredParcelReturnedToSender() {
            Parcel parcel = stored(ParcelStatusEnum.EXPIRED, apm(1L, 5, 0));

            assertThat(service.returnToSender(10L, operator()).getCurrentStatus())
                    .isEqualTo(ParcelStatusEnum.RETURNED);
            verify(notificationService).createNotification(eq(parcel.getSender()), eq(parcel),
                    eq(NotificationTypeEnum.PARCEL_RETURNED), anyString(), anyString());
        }

        @Test
        void readyParcelCannotBeReturned() {
            readyParcel(apm(1L, 5, 1));

            assertThatThrownBy(() -> service.returnToSender(10L, operator()))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        void updateAllowedBeforeDelivery() {
            Parcel parcel = stored(ParcelStatusEnum.REGISTERED, apm(1L, 5, 0));
            ParcelUpdateDTO dto = ParcelUpdateDTO.builder().weight(new BigDecimal("4.00")).build();

            service.updateParcel(10L, dto, operator());

            assertThat(parcel.getWeight()).isEqualByComparingTo("4.00");
            assertThat(parcel.getSizeCategory()).isEqualTo(ParcelSizeCategoryEnum.SMALL);
        }

        @Test
        void updateRejectedAfterDelivery() {
            readyParcel(apm(1L, 5, 1));

            assertThatThrownBy(() -> service.updateParcel(10L, ParcelUpdateDTO.builder().build(), operator()))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        void onlyRegisteredParcelCanBeDeleted() {
            Parcel parcel = stored(ParcelStatusEnum.REGISTERED, apm(1L, 5, 0));

            service.deleteParcel(10L, admin());

            assertThat(parcel.isDeleted()).isTrue();
            verify(auditLogService).log(anyString(), eq(10L), eq(AuditActionEnum.DELETE), eq("admin"), anyString());
        }

        @Test
        void inTransitParcelCannotBeDeleted() {
            Parcel parcel = stored(ParcelStatusEnum.IN_TRANSIT, apm(1L, 5, 0));

            assertThatThrownBy(() -> service.deleteParcel(10L, admin())).isInstanceOf(BadRequestException.class);
            assertThat(parcel.isDeleted()).isFalse();
        }
    }
}
