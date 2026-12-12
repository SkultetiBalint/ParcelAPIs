package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.config.ParcelProperties;
import org.example.exception.BadRequestException;
import org.example.exception.ConflictException;
import org.example.exception.NotFoundException;
import org.example.mapper.ParcelMapper;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelDeliverToApmDTO;
import org.example.models.dto.ParcelDTOs.ParcelPickupDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelStatusChangeDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.models.dto.ParcelDTOs.PickupCodeResponseDTO;
import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Client;
import org.example.models.entity.Parcel;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.NotificationTypeEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.enums.TrackingEventTypeEnum;
import org.example.models.repository.ApmRepository;
import org.example.models.repository.ClientRepository;
import org.example.models.repository.ParcelRepository;
import org.example.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A csomag-életciklus üzleti logikája.
 *
 * <p>Adathozzáférés: ADMIN és OPERATOR minden csomagot lát; CLIENT csak azokat,
 * amelyeknek feladója vagy címzettje. Más csomagjára a válasz 404, így annak
 * létezése sem derül ki.</p>
 *
 * <p>Minden módosító művelet: státuszellenőrzés ({@link ParcelStatusEnum#canTransitionTo}),
 * nyomkövetési esemény, értesítés és audit bejegyzés a bejelentkezett felhasználó nevével.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParcelService {

    private static final Set<ParcelStatusEnum> MANUAL_TRANSPORT_STATUSES =
            Set.of(ParcelStatusEnum.IN_TRANSIT, ParcelStatusEnum.AT_DEPOT);
    private static final Set<ParcelStatusEnum> EDITABLE_STATUSES =
            Set.of(ParcelStatusEnum.REGISTERED, ParcelStatusEnum.IN_TRANSIT, ParcelStatusEnum.AT_DEPOT);

    private final ParcelRepository parcelRepository;
    private final ClientRepository clientRepository;
    private final ApmRepository apmRepository;
    private final ParcelMapper parcelMapper;
    private final TrackingService trackingService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final ParcelExpiryService parcelExpiryService;
    private final PickupCodeGenerator pickupCodeGenerator;
    private final ParcelProperties parcelProperties;
    private final Clock clock;

    // ------------------------------------------------------------------
    //  Lekérdezések
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ParcelResponseDTO> getParcels(AppUserPrincipal actor) {
        List<Parcel> parcels = actor.isClient()
                ? parcelRepository.findAllForClient(actor.getClientId())
                : parcelRepository.findAllByDeletedFalseOrderByCreatedAtDesc();
        return parcels.stream().map(parcelMapper::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public ParcelResponseDTO getParcel(Long id, AppUserPrincipal actor) {
        return parcelMapper.toDTO(getVisibleParcel(id, actor));
    }

    @Transactional(readOnly = true)
    public List<TrackingResponseDTO> getTrackings(Long id, boolean descending, AppUserPrincipal actor) {
        Parcel parcel = getVisibleParcel(id, actor);
        return trackingService.getForParcel(parcel.getId(), descending);
    }

    /** Az átvételi kód csak a címzett ügyfélnek, átvehető állapotban adható ki. */
    @Transactional(readOnly = true)
    public PickupCodeResponseDTO getPickupCode(Long id, AppUserPrincipal actor) {
        Parcel parcel = getActiveParcel(id);
        if (!parcel.isReceiver(actor.getClientId())) {
            throw parcelNotFound();
        }
        if (parcel.getCurrentStatus() != ParcelStatusEnum.READY_FOR_PICKUP) {
            throw new BadRequestException(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "A csomag jelenleg nem vehető át, ezért nincs érvényes átvételi kódja.");
        }
        Apm apm = parcel.getTargetApm();
        return PickupCodeResponseDTO.builder()
                .parcelId(parcel.getId())
                .parcelNumber(parcel.getParcelNumber())
                .pickupCode(parcel.getPickupCode())
                .pickupDeadline(parcel.getPickupDeadline())
                .apmCode(apm.getApmCode())
                .apmName(apm.getName())
                .apmAddress(apm.getAddress() + ", " + apm.getCity())
                .build();
    }

    // ------------------------------------------------------------------
    //  Létrehozás és módosítás (ADMIN, OPERATOR)
    // ------------------------------------------------------------------

    @Transactional
    public ParcelResponseDTO createParcel(ParcelCreateDTO dto, AppUserPrincipal actor) {
        String senderEmail = normalizeEmail(dto.getSenderEmail());
        String receiverEmail = normalizeEmail(dto.getReceiverEmail());
        if (senderEmail.equals(receiverEmail)) {
            throw new BadRequestException(OwnStatusCodeEnum.BAD_REQUEST,
                    "A feladó és a címzett nem lehet ugyanaz.");
        }
        if (parcelRepository.existsByParcelNumber(dto.getParcelNumber())) {
            throw new ConflictException(OwnStatusCodeEnum.CONFLICT,
                    "Ez a csomagszám már foglalt: " + dto.getParcelNumber());
        }

        Client sender = getActiveClientByEmail(senderEmail, "feladó");
        Client receiver = getActiveClientByEmail(receiverEmail, "címzett");
        Apm targetApm = getActiveApm(dto.getTargetApmId());

        Parcel parcel = new Parcel();
        parcel.setParcelNumber(dto.getParcelNumber());
        parcel.setSender(sender);
        parcel.setReceiver(receiver);
        parcel.setTargetApm(targetApm);
        parcel.setWeight(dto.getWeight());
        parcel.setSizeCategory(dto.getSizeCategory());
        parcel.setCurrentStatus(ParcelStatusEnum.REGISTERED);
        Parcel saved = parcelRepository.save(parcel);

        trackingService.record(saved, TrackingEventTypeEnum.PARCEL_CREATED,
                "Csomag rögzítve, cél automata: " + targetApm.getApmCode(), actor.getUsername(), targetApm);
        notificationService.createNotification(receiver, saved, NotificationTypeEnum.PARCEL_CREATED,
                "Csomagod érkezik",
                "A(z) " + saved.getParcelNumber() + " csomagot rögzítették, cél automata: "
                        + targetApm.getName() + ".");
        auditLogService.log(AuditLogService.ENTITY_PARCEL, saved.getId(), AuditActionEnum.CREATE,
                actor.getUsername(), "Csomag rögzítve, cél automata: " + targetApm.getApmCode());

        return parcelMapper.toDTO(saved);
    }

    @Transactional
    public ParcelResponseDTO updateParcel(Long id, ParcelUpdateDTO dto, AppUserPrincipal actor) {
        Parcel parcel = getActiveParcel(id);
        if (!EDITABLE_STATUSES.contains(parcel.getCurrentStatus())) {
            throw new BadRequestException(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "A csomag adatai kiszállítás után már nem módosíthatók.");
        }
        if (dto.getTargetApmId() != null) {
            parcel.setTargetApm(getActiveApm(dto.getTargetApmId()));
        }
        if (dto.getWeight() != null) {
            parcel.setWeight(dto.getWeight());
        }
        if (dto.getSizeCategory() != null) {
            parcel.setSizeCategory(dto.getSizeCategory());
        }
        trackingService.record(parcel, TrackingEventTypeEnum.PARCEL_UPDATED, "Csomag adatai módosítva",
                actor.getUsername(), parcel.getTargetApm());
        auditLogService.log(AuditLogService.ENTITY_PARCEL, parcel.getId(), AuditActionEnum.UPDATE,
                actor.getUsername(), "Csomag adatai módosítva");
        return parcelMapper.toDTO(parcel);
    }

    /** Szállítási állapot rögzítése: IN_TRANSIT vagy AT_DEPOT. */
    @Transactional
    public ParcelResponseDTO changeTransportStatus(Long id, ParcelStatusChangeDTO dto, AppUserPrincipal actor) {
        ParcelStatusEnum target = dto.getStatus();
        if (!MANUAL_TRANSPORT_STATUSES.contains(target)) {
            throw new BadRequestException(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "Ezen a végponton csak IN_TRANSIT vagy AT_DEPOT állapot rögzíthető.");
        }
        Parcel parcel = getActiveParcel(id);
        ensureTransition(parcel, target);
        parcel.setCurrentStatus(target);

        boolean inTransit = target == ParcelStatusEnum.IN_TRANSIT;
        String description = inTransit ? "A csomag úton van" : "A csomag a telephelyre érkezett";
        trackingService.record(parcel, inTransit ? TrackingEventTypeEnum.IN_TRANSIT : TrackingEventTypeEnum.AT_DEPOT,
                description, actor.getUsername(), null);
        notificationService.createNotification(parcel.getReceiver(), parcel, NotificationTypeEnum.STATUS_CHANGED,
                "Csomagod állapota változott", "A(z) " + parcel.getParcelNumber() + ": " + description + ".");
        auditLogService.log(AuditLogService.ENTITY_PARCEL, parcel.getId(), AuditActionEnum.STATUS_CHANGE,
                actor.getUsername(), "Új állapot: " + target);
        return parcelMapper.toDTO(parcel);
    }

    /**
     * Kiszállítás automatába: helyfoglalás, átvételi kód és határidő generálása.
     * A párhuzamos foglalást az Apm @Version mezője (optimista zár) akadályozza meg.
     */
    @Transactional
    public ParcelResponseDTO deliverParcelToApm(Long id, ParcelDeliverToApmDTO dto, AppUserPrincipal actor) {
        Parcel parcel = getActiveParcel(id);
        ensureTransition(parcel, ParcelStatusEnum.READY_FOR_PICKUP);
        Apm apm = getActiveApm(dto.getApmId());
        if (!apm.hasFreeSlot()) {
            throw new BadRequestException(OwnStatusCodeEnum.APM_CAPACITY_FULL,
                    "Az automata megtelt: " + apm.getApmCode() + ". Válassz másik automatát.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        parcel.setTargetApm(apm);
        parcel.setDeliveredToApmAt(now);
        parcel.setPickupDeadline(now.plus(parcelProperties.pickupWindow()));
        parcel.setPickupCode(pickupCodeGenerator.generate());
        parcel.setCurrentStatus(ParcelStatusEnum.READY_FOR_PICKUP);
        apm.occupySlot();

        trackingService.record(parcel, TrackingEventTypeEnum.READY_FOR_PICKUP,
                "A csomag bekerült a(z) " + apm.getApmCode() + " automatába, átvehető", actor.getUsername(), apm);
        notificationService.createNotification(parcel.getReceiver(), parcel,
                NotificationTypeEnum.PARCEL_READY_FOR_PICKUP, "A csomagod átvehető",
                "A(z) " + parcel.getParcelNumber() + " csomag megérkezett a(z) " + apm.getName()
                        + " automatába (" + apm.getAddress() + "). Átvételi kód: " + parcel.getPickupCode()
                        + ". Határidő: " + parcel.getPickupDeadline().toLocalDate() + ".");
        auditLogService.log(AuditLogService.ENTITY_PARCEL, parcel.getId(), AuditActionEnum.DELIVER_TO_APM,
                actor.getUsername(), "Kiszállítva: " + apm.getApmCode());
        return parcelMapper.toDTO(parcel);
    }

    /**
     * Átvétel kóddal. A címzett ügyfél (CLIENT) saját csomagjánál, illetve
     * ADMIN/OPERATOR a címzett nevében rögzítheti. Lejárt határidőnél a csomag
     * külön tranzakcióban EXPIRED állapotba kerül, majd a kérés 400-zal zárul.
     */
    @Transactional
    public ParcelResponseDTO pickupParcel(Long id, ParcelPickupDTO dto, AppUserPrincipal actor) {
        Parcel parcel = getActiveParcel(id);
        if (actor.isClient() && !parcel.isReceiver(actor.getClientId())) {
            throw parcelNotFound();
        }
        if (parcel.getCurrentStatus() != ParcelStatusEnum.READY_FOR_PICKUP) {
            throw new BadRequestException(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "A csomag nem vehető át ebben az állapotban: " + parcel.getCurrentStatus() + ".");
        }
        if (LocalDateTime.now(clock).isAfter(parcel.getPickupDeadline())) {
            parcelExpiryService.expireIfOverdue(parcel.getId());
            throw new BadRequestException(OwnStatusCodeEnum.PICKUP_DEADLINE_EXPIRED,
                    "Az átvételi határidő lejárt, a csomag már nem vehető át.");
        }
        if (!codesMatch(parcel.getPickupCode(), dto.getPickupCode())) {
            log.info("Hibás átvételi kód (parcelId={}, user={})", parcel.getId(), actor.getUsername());
            throw new BadRequestException(OwnStatusCodeEnum.INVALID_PICKUP_CODE, "Hibás átvételi kód.");
        }

        Apm apm = parcel.getTargetApm();
        parcel.setPickedUpAt(LocalDateTime.now(clock));
        parcel.setCurrentStatus(ParcelStatusEnum.PICKED_UP);
        apm.releaseSlot();

        trackingService.record(parcel, TrackingEventTypeEnum.PICKED_UP, "A címzett átvette a csomagot",
                actor.getUsername(), apm);
        notificationService.createNotification(parcel.getSender(), parcel, NotificationTypeEnum.PICKUP_CONFIRMED,
                "A csomagot átvették", "A(z) " + parcel.getParcelNumber() + " csomagot a címzett átvette.");
        auditLogService.log(AuditLogService.ENTITY_PARCEL, parcel.getId(), AuditActionEnum.PICKUP,
                actor.getUsername(), "Átvétel átvételi kóddal");
        return parcelMapper.toDTO(parcel);
    }

    /** Lejárt csomag visszaküldése a feladónak (EXPIRED -> RETURNED). */
    @Transactional
    public ParcelResponseDTO returnToSender(Long id, AppUserPrincipal actor) {
        Parcel parcel = getActiveParcel(id);
        ensureTransition(parcel, ParcelStatusEnum.RETURNED);
        parcel.setCurrentStatus(ParcelStatusEnum.RETURNED);

        trackingService.record(parcel, TrackingEventTypeEnum.RETURNED, "A csomag visszakerült a feladóhoz",
                actor.getUsername(), null);
        notificationService.createNotification(parcel.getSender(), parcel, NotificationTypeEnum.PARCEL_RETURNED,
                "Csomagod visszaérkezett",
                "A(z) " + parcel.getParcelNumber() + " csomagot nem vették át, visszakerült hozzád.");
        auditLogService.log(AuditLogService.ENTITY_PARCEL, parcel.getId(), AuditActionEnum.RETURN,
                actor.getUsername(), "Visszaküldve a feladónak");
        return parcelMapper.toDTO(parcel);
    }

    /** Tévesen rögzített csomag logikai törlése; csak REGISTERED állapotban (ADMIN). */
    @Transactional
    public void deleteParcel(Long id, AppUserPrincipal actor) {
        Parcel parcel = getActiveParcel(id);
        if (parcel.getCurrentStatus() != ParcelStatusEnum.REGISTERED) {
            throw new BadRequestException(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "Csak még el nem indított (REGISTERED) csomag törölhető.");
        }
        parcel.setDeleted(true);
        auditLogService.log(AuditLogService.ENTITY_PARCEL, parcel.getId(), AuditActionEnum.DELETE,
                actor.getUsername(), "Csomag logikailag törölve");
    }

    // ------------------------------------------------------------------
    //  Segédmetódusok
    // ------------------------------------------------------------------

    private Parcel getVisibleParcel(Long id, AppUserPrincipal actor) {
        Parcel parcel = getActiveParcel(id);
        if (actor.isClient() && !parcel.involvesClient(actor.getClientId())) {
            throw parcelNotFound();
        }
        return parcel;
    }

    private Parcel getActiveParcel(Long id) {
        return parcelRepository.findByIdAndDeletedFalse(id).orElseThrow(this::parcelNotFound);
    }

    private NotFoundException parcelNotFound() {
        return new NotFoundException(OwnStatusCodeEnum.PARCEL_NOT_FOUND, "A csomag nem található.");
    }

    private void ensureTransition(Parcel parcel, ParcelStatusEnum target) {
        if (!parcel.getCurrentStatus().canTransitionTo(target)) {
            throw new BadRequestException(OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "Nem megengedett állapotváltás: " + parcel.getCurrentStatus() + " -> " + target + ".");
        }
    }

    private Client getActiveClientByEmail(String email, String side) {
        return clientRepository.findByEmailAndStatus(email, ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                        "Nincs aktív ügyfél ezzel az e-mail címmel (" + side + ")."));
    }

    private Apm getActiveApm(Long id) {
        return apmRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException(OwnStatusCodeEnum.APM_NOT_FOUND,
                        "Az automata nem található vagy inaktív."));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Időzítés-független összehasonlítás, kis- és nagybetűtől függetlenül. */
    private static boolean codesMatch(String expected, String provided) {
        if (expected == null || provided == null) {
            return false;
        }
        byte[] a = expected.getBytes(StandardCharsets.UTF_8);
        byte[] b = provided.trim().toUpperCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(a, b);
    }
}
