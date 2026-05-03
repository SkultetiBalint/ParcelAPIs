package org.example.service;

import org.example.exception.BadRequestException;
import org.example.exception.NotFoundException;
import org.example.mapper.ParcelMapper;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelDeliverToApmDTO;
import org.example.models.dto.ParcelDTOs.ParcelPickupDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Client;
import org.example.models.entity.Parcel;
import org.example.models.enums.ClientRoleEnum;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.ParcelSizeCategoryEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.enums.TrackingEventTypeEnum;
import org.example.models.repository.ApmRepository;
import org.example.models.repository.ClientRepository;
import org.example.models.repository.ParcelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A {@link ParcelService} fő üzleti logikájának egységtesztjei. A repository, mapper és segéd service-ek
 * mockoltak. A pozitív és hiba útvonalakat is fedjük (pl. APM tele, érvénytelen átvételi kód, lejárt határidő).
 */
@ExtendWith(MockitoExtension.class)
class ParcelServiceTest {

    @Mock private ParcelRepository parcelRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private ApmRepository apmRepository;
    @Mock private ParcelMapper parcelMapper;
    @Mock private TrackingService trackingService;
    @Mock private NotificationService notificationService;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private ParcelService parcelService;

    private Client sender;
    private Client receiver;
    private Apm apm;

    @BeforeEach
    void setup() {
        sender = new Client();
        sender.setId(1L);
        sender.setEmail("sender@example.com");
        sender.setStatus(ClientStatusEnum.ACTIVE);
        sender.setRole(ClientRoleEnum.CLIENT);

        receiver = new Client();
        receiver.setId(2L);
        receiver.setEmail("receiver@example.com");
        receiver.setStatus(ClientStatusEnum.ACTIVE);
        receiver.setRole(ClientRoleEnum.CLIENT);

        apm = new Apm();
        apm.setId(10L);
        apm.setApmCode("APM-BP01");
        apm.setName("Budapest 1.");
        apm.setCapacity(20);
        apm.setCurrentLoad(0);
        apm.setActive(true);
    }

    @Test
    @DisplayName("createParcel: érvényes adatokkal sikeresen létrehoz egy csomagot")
    void createParcel_success() {
        ParcelCreateDTO dto = ParcelCreateDTO.builder()
                .parcelNumber("PCL-ABC123")
                .senderEmail(sender.getEmail())
                .receiverEmail(receiver.getEmail())
                .targetApmId(apm.getId())
                .weight(new BigDecimal("1.50"))
                .sizeCategory(ParcelSizeCategoryEnum.SMALL)
                .build();

        when(parcelRepository.findByParcelNumberAndDeletedFalse(dto.getParcelNumber()))
                .thenReturn(Optional.empty());
        when(clientRepository.findByEmailAndStatus(sender.getEmail(), ClientStatusEnum.ACTIVE))
                .thenReturn(Optional.of(sender));
        when(clientRepository.findByEmailAndStatus(receiver.getEmail(), ClientStatusEnum.ACTIVE))
                .thenReturn(Optional.of(receiver));
        when(apmRepository.findByIdAndActiveTrue(apm.getId())).thenReturn(Optional.of(apm));

        Parcel entity = new Parcel();
        when(parcelMapper.toEntity(dto)).thenReturn(entity);
        when(parcelRepository.save(any(Parcel.class))).thenAnswer(inv -> inv.getArgument(0));
        when(parcelMapper.toDTO(any(Parcel.class)))
                .thenReturn(ParcelResponseDTO.builder().parcelNumber(dto.getParcelNumber()).build());

        ParcelResponseDTO result = parcelService.createParcel(dto);

        assertThat(result).isNotNull();
        assertThat(result.getParcelNumber()).isEqualTo("PCL-ABC123");
        assertThat(entity.getCurrentStatus()).isEqualTo(ParcelStatusEnum.REGISTERED);
        assertThat(entity.getSender()).isEqualTo(sender);
        assertThat(entity.getReceiver()).isEqualTo(receiver);
        assertThat(entity.getTargetApm()).isEqualTo(apm);

        verify(trackingService).createSystemTracking(any(Parcel.class), eq(TrackingEventTypeEnum.PARCEL_CREATED),
                anyString(), eq("system"), eq(apm));
        verify(notificationService).createNotification(eq(receiver), any(Parcel.class), any(), anyString(), anyString());
        verify(auditLogService).log(eq("PARCEL"), any(), any(), eq(sender.getEmail()), anyString());
    }

    @Test
    @DisplayName("createParcel: ugyanaz a feladó és címzett — BadRequest")
    void createParcel_sameSenderAndReceiver_throws() {
        ParcelCreateDTO dto = ParcelCreateDTO.builder()
                .parcelNumber("PCL-XX1")
                .senderEmail("a@a.com")
                .receiverEmail("a@a.com")
                .targetApmId(apm.getId())
                .weight(BigDecimal.ONE)
                .sizeCategory(ParcelSizeCategoryEnum.SMALL)
                .build();

        assertThatThrownBy(() -> parcelService.createParcel(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Sender and receiver");

        verify(parcelRepository, never()).save(any());
    }

    @Test
    @DisplayName("createParcel: meglévő csomagszám — BadRequest")
    void createParcel_duplicateParcelNumber_throws() {
        ParcelCreateDTO dto = ParcelCreateDTO.builder()
                .parcelNumber("PCL-DUP")
                .senderEmail(sender.getEmail())
                .receiverEmail(receiver.getEmail())
                .targetApmId(apm.getId())
                .weight(BigDecimal.ONE)
                .sizeCategory(ParcelSizeCategoryEnum.SMALL)
                .build();

        when(parcelRepository.findByParcelNumberAndDeletedFalse("PCL-DUP"))
                .thenReturn(Optional.of(new Parcel()));

        assertThatThrownBy(() -> parcelService.createParcel(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("deliverParcelToApm: sikeres átadás — pickup kód generálódik, kihasználtság nő")
    void deliverParcelToApm_success() {
        Parcel parcel = baseParcel();
        parcel.setCurrentStatus(ParcelStatusEnum.REGISTERED);

        when(parcelRepository.findByIdAndDeletedFalse(parcel.getId())).thenReturn(Optional.of(parcel));
        when(apmRepository.findByIdAndActiveTrue(apm.getId())).thenReturn(Optional.of(apm));
        when(parcelRepository.save(any(Parcel.class))).thenAnswer(inv -> inv.getArgument(0));
        when(parcelMapper.toDTO(any())).thenReturn(ParcelResponseDTO.builder().build());

        ParcelDeliverToApmDTO dto = new ParcelDeliverToApmDTO(apm.getId(), "operator");
        parcelService.deliverParcelToApm(parcel.getId(), dto);

        assertThat(parcel.getCurrentStatus()).isEqualTo(ParcelStatusEnum.READY_FOR_PICKUP);
        assertThat(parcel.getPickupCode()).isNotNull().hasSize(8);
        assertThat(parcel.getPickupDeadline()).isAfter(LocalDateTime.now());
        assertThat(apm.getCurrentLoad()).isEqualTo(1);
    }

    @Test
    @DisplayName("deliverParcelToApm: az APM tele — APM_CAPACITY_FULL")
    void deliverParcelToApm_capacityFull_throws() {
        Parcel parcel = baseParcel();
        parcel.setCurrentStatus(ParcelStatusEnum.REGISTERED);
        apm.setCurrentLoad(20);

        when(parcelRepository.findByIdAndDeletedFalse(parcel.getId())).thenReturn(Optional.of(parcel));
        when(apmRepository.findByIdAndActiveTrue(apm.getId())).thenReturn(Optional.of(apm));

        ParcelDeliverToApmDTO dto = new ParcelDeliverToApmDTO(apm.getId(), "operator");
        assertThatThrownBy(() -> parcelService.deliverParcelToApm(parcel.getId(), dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("capacity is full");

        assertThat(parcel.getCurrentStatus()).isEqualTo(ParcelStatusEnum.REGISTERED);
        verify(parcelRepository, never()).save(any());
    }

    @Test
    @DisplayName("deliverParcelToApm: már átvett csomag — INVALID_STATUS_TRANSITION")
    void deliverParcelToApm_alreadyPickedUp_throws() {
        Parcel parcel = baseParcel();
        parcel.setCurrentStatus(ParcelStatusEnum.PICKED_UP);

        when(parcelRepository.findByIdAndDeletedFalse(parcel.getId())).thenReturn(Optional.of(parcel));
        when(apmRepository.findByIdAndActiveTrue(apm.getId())).thenReturn(Optional.of(apm));

        ParcelDeliverToApmDTO dto = new ParcelDeliverToApmDTO(apm.getId(), "operator");
        assertThatThrownBy(() -> parcelService.deliverParcelToApm(parcel.getId(), dto))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("pickupParcel: sikeres átvétel — státusz PICKED_UP, kihasználtság csökken")
    void pickupParcel_success() {
        Parcel parcel = baseParcel();
        parcel.setCurrentStatus(ParcelStatusEnum.READY_FOR_PICKUP);
        parcel.setPickupCode("ABCD1234");
        parcel.setPickupDeadline(LocalDateTime.now().plusDays(1));
        apm.setCurrentLoad(5);

        when(parcelRepository.findByIdAndDeletedFalse(parcel.getId())).thenReturn(Optional.of(parcel));
        when(parcelRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(parcelMapper.toDTO(any())).thenReturn(ParcelResponseDTO.builder().build());

        ParcelPickupDTO dto = new ParcelPickupDTO("ABCD1234", "client");
        parcelService.pickupParcel(parcel.getId(), dto);

        assertThat(parcel.getCurrentStatus()).isEqualTo(ParcelStatusEnum.PICKED_UP);
        assertThat(parcel.getPickedUpAt()).isNotNull();
        assertThat(apm.getCurrentLoad()).isEqualTo(4);
    }

    @Test
    @DisplayName("pickupParcel: helytelen kód — INVALID_PICKUP_CODE")
    void pickupParcel_wrongCode_throws() {
        Parcel parcel = baseParcel();
        parcel.setCurrentStatus(ParcelStatusEnum.READY_FOR_PICKUP);
        parcel.setPickupCode("CORRECT");
        parcel.setPickupDeadline(LocalDateTime.now().plusDays(1));

        when(parcelRepository.findByIdAndDeletedFalse(parcel.getId())).thenReturn(Optional.of(parcel));

        ParcelPickupDTO dto = new ParcelPickupDTO("WRONG", "client");
        assertThatThrownBy(() -> parcelService.pickupParcel(parcel.getId(), dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid pickup code");
    }

    @Test
    @DisplayName("pickupParcel: lejárt határidő — átállítja EXPIRED-re és hibát dob")
    void pickupParcel_expired_setsExpiredAndThrows() {
        Parcel parcel = baseParcel();
        parcel.setCurrentStatus(ParcelStatusEnum.READY_FOR_PICKUP);
        parcel.setPickupCode("CODE");
        parcel.setPickupDeadline(LocalDateTime.now().minusDays(1));

        when(parcelRepository.findByIdAndDeletedFalse(parcel.getId())).thenReturn(Optional.of(parcel));
        when(parcelRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ParcelPickupDTO dto = new ParcelPickupDTO("CODE", "client");
        assertThatThrownBy(() -> parcelService.pickupParcel(parcel.getId(), dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired");

        assertThat(parcel.getCurrentStatus()).isEqualTo(ParcelStatusEnum.EXPIRED);
        verify(parcelRepository, times(1)).save(parcel);
    }

    @Test
    @DisplayName("pickupParcel: nem READY_FOR_PICKUP státusz — INVALID_STATUS_TRANSITION")
    void pickupParcel_wrongStatus_throws() {
        Parcel parcel = baseParcel();
        parcel.setCurrentStatus(ParcelStatusEnum.REGISTERED);

        when(parcelRepository.findByIdAndDeletedFalse(parcel.getId())).thenReturn(Optional.of(parcel));

        ParcelPickupDTO dto = new ParcelPickupDTO("CODE", "client");
        assertThatThrownBy(() -> parcelService.pickupParcel(parcel.getId(), dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not ready");
    }

    @Test
    @DisplayName("getParcelById: nem létező — NotFoundException")
    void getParcelById_notFound() {
        when(parcelRepository.findByIdAndDeletedFalse(anyLong())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> parcelService.getParcelById(99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("deleteParcel: soft-delete — deleted=true, audit log írás")
    void deleteParcel_softDeletes() {
        Parcel parcel = baseParcel();
        when(parcelRepository.findByIdAndDeletedFalse(parcel.getId())).thenReturn(Optional.of(parcel));
        when(parcelRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        parcelService.deleteParcel(parcel.getId());

        assertThat(parcel.isDeleted()).isTrue();
        verify(auditLogService).log(eq("PARCEL"), eq(parcel.getId()), any(), eq("system"), anyString());
    }

    private Parcel baseParcel() {
        Parcel p = new Parcel();
        p.setId(100L);
        p.setParcelNumber("PCL-TEST");
        p.setSender(sender);
        p.setReceiver(receiver);
        p.setTargetApm(apm);
        p.setSizeCategory(ParcelSizeCategoryEnum.SMALL);
        p.setWeight(BigDecimal.ONE);
        return p;
    }
}
