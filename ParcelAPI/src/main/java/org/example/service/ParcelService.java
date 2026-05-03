package org.example.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exception.BadRequestException;
import org.example.exception.NotFoundException;
import org.example.mapper.ParcelMapper;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelDeliverToApmDTO;
import org.example.models.dto.ParcelDTOs.ParcelPickupDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.models.entity.Apm;
import org.example.models.entity.Client;
import org.example.models.entity.Parcel;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.ClientRoleEnum;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.NotificationTypeEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.enums.TrackingEventTypeEnum;
import org.example.models.repository.ApmRepository;
import org.example.models.repository.ClientRepository;
import org.example.models.repository.ParcelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@AllArgsConstructor
public class ParcelService {

    private final ParcelRepository parcelRepository;
    private final ClientRepository clientRepository;
    private final ApmRepository apmRepository;
    private final ParcelMapper parcelMapper;
    private final TrackingService trackingService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public List<ParcelResponseDTO> getAllParcels() {
        List<Parcel> parcels = parcelRepository.findAllByDeletedFalse();
        autoExpireOverdueParcels(parcels);
        return parcels.stream()
                .map(parcelMapper::toDTO)
                .toList();
    }

    public ParcelResponseDTO getParcelById(Long id) {
        Parcel parcel = getActiveParcel(id);
        autoExpireOverdueParcels(List.of(parcel));
        return parcelMapper.toDTO(parcel);
    }

    /**
     * Lazy "auto-expire" mechanizmus: az olvasáskor átállítja a lejárt
     * READY_FOR_PICKUP csomagokat EXPIRED státuszra, és felszabadítja a
     * helyet az automatában. A művelet minden lejárt csomaghoz tracking
     * eseményt és audit naplót is rögzít.
     */
    @Transactional
    protected void autoExpireOverdueParcels(List<Parcel> parcels) {
        LocalDateTime now = LocalDateTime.now();
        for (Parcel parcel : parcels) {
            if (parcel.getCurrentStatus() != ParcelStatusEnum.READY_FOR_PICKUP) continue;
            if (parcel.getPickupDeadline() == null) continue;
            if (!now.isAfter(parcel.getPickupDeadline())) continue;

            parcel.setCurrentStatus(ParcelStatusEnum.EXPIRED);
            Apm apm = parcel.getTargetApm();
            if (apm != null && apm.getCurrentLoad() != null && apm.getCurrentLoad() > 0) {
                apm.setCurrentLoad(apm.getCurrentLoad() - 1);
            }
            parcelRepository.save(parcel);

            try {
                trackingService.createSystemTracking(
                        parcel,
                        TrackingEventTypeEnum.EXPIRED,
                        "A csomag átvételi határideje lejárt",
                        "system",
                        apm
                );
                auditLogService.log(
                        "PARCEL",
                        parcel.getId(),
                        AuditActionEnum.STATUS_CHANGE,
                        "system",
                        "Auto-expire: pickup deadline lejárt"
                );
            } catch (Exception ex) {
                log.warn("Auto-expire: tracking/audit írása sikertelen parcel {}: {}",
                        parcel.getId(), ex.getMessage());
            }
        }
    }

    @Transactional
    public ParcelResponseDTO createParcel(ParcelCreateDTO dto) {
        validateSenderReceiver(dto.getSenderEmail(), dto.getReceiverEmail());

        parcelRepository.findByParcelNumberAndDeletedFalse(dto.getParcelNumber())
                .ifPresent(existing -> {
                    throw new BadRequestException(
                            OwnStatusCodeEnum.BAD_REQUEST,
                            "Parcel number already exists: " + dto.getParcelNumber()
                    );
                });

        Client sender = getActiveClientByEmail(dto.getSenderEmail(), "sender");
        Client receiver = getActiveClientByEmail(dto.getReceiverEmail(), "receiver");
        Apm targetApm = getActiveApm(dto.getTargetApmId());

        Parcel parcel = parcelMapper.toEntity(dto);
        parcel.setSender(sender);
        parcel.setReceiver(receiver);
        parcel.setTargetApm(targetApm);
        parcel.setCurrentStatus(ParcelStatusEnum.REGISTERED);
        parcel.setDeleted(false);

        Parcel saved = parcelRepository.save(parcel);

        trackingService.createSystemTracking(
                saved,
                TrackingEventTypeEnum.PARCEL_CREATED,
                "Parcel registered for target APM " + targetApm.getApmCode(),
                "system",
                targetApm
        );

        notificationService.createNotification(
                receiver,
                saved,
                NotificationTypeEnum.PARCEL_CREATED,
                "Parcel registered",
                "Parcel " + saved.getParcelNumber() + " was registered for APM " + targetApm.getName() + "."
        );

        auditLogService.log(
                "PARCEL",
                saved.getId(),
                AuditActionEnum.CREATE,
                sender.getEmail(),
                "Parcel created for receiver " + receiver.getEmail() + " and target APM " + targetApm.getApmCode()
        );

        return parcelMapper.toDTO(saved);
    }

    @Transactional
    public ParcelResponseDTO updateParcel(ParcelUpdateDTO dto) {
        Parcel parcel = getActiveParcel(dto.getId());

        parcelMapper.updateEntity(dto, parcel);

        if (dto.getSenderEmail() != null) {
            parcel.setSender(getActiveClientByEmail(dto.getSenderEmail(), "sender"));
        }

        if (dto.getReceiverEmail() != null) {
            parcel.setReceiver(getActiveClientByEmail(dto.getReceiverEmail(), "receiver"));
        }

        if (dto.getTargetApmId() != null) {
            parcel.setTargetApm(getActiveApm(dto.getTargetApmId()));
        }

        validateSenderReceiver(parcel.getSender().getEmail(), parcel.getReceiver().getEmail());

        Parcel saved = parcelRepository.save(parcel);
        auditLogService.log("PARCEL", saved.getId(), AuditActionEnum.UPDATE, "system", "Parcel metadata updated");

        return parcelMapper.toDTO(saved);
    }

    @Transactional
    public ParcelResponseDTO deliverParcelToApm(Long id, ParcelDeliverToApmDTO dto) {
        Parcel parcel = getActiveParcel(id);
        Apm apm = getActiveApm(dto.getApmId());

        if (parcel.getCurrentStatus() == ParcelStatusEnum.PICKED_UP
                || parcel.getCurrentStatus() == ParcelStatusEnum.EXPIRED
                || parcel.getCurrentStatus() == ParcelStatusEnum.RETURNED) {
            throw new BadRequestException(
                    OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "Parcel cannot be delivered to APM from status " + parcel.getCurrentStatus()
            );
        }

        if (apm.getCurrentLoad() >= apm.getCapacity()) {
            throw new BadRequestException(
                    OwnStatusCodeEnum.APM_CAPACITY_FULL,
                    "APM capacity is full for " + apm.getApmCode()
            );
        }

        parcel.setTargetApm(apm);
        parcel.setDeliveredToApmAt(LocalDateTime.now());
        parcel.setPickupDeadline(parcel.getDeliveredToApmAt().plusDays(3));
        parcel.setPickupCode(generatePickupCode());
        parcel.setCurrentStatus(ParcelStatusEnum.READY_FOR_PICKUP);

        apm.setCurrentLoad(apm.getCurrentLoad() + 1);

        Parcel saved = parcelRepository.save(parcel);

        trackingService.createSystemTracking(
                saved,
                TrackingEventTypeEnum.READY_FOR_PICKUP,
                "Parcel delivered to APM " + apm.getApmCode() + " and is ready for pickup",
                dto.getPerformedBy(),
                apm
        );

        notificationService.createNotification(
                saved.getReceiver(),
                saved,
                NotificationTypeEnum.PARCEL_READY_FOR_PICKUP,
                "Parcel ready for pickup",
                "Parcel " + saved.getParcelNumber()
                        + " arrived to APM " + apm.getName()
                        + ". Pickup code: " + saved.getPickupCode()
        );

        auditLogService.log(
                "PARCEL",
                saved.getId(),
                AuditActionEnum.DELIVER_TO_APM,
                dto.getPerformedBy(),
                "Parcel delivered to APM " + apm.getApmCode()
        );

        return parcelMapper.toDTO(saved);
    }

    @Transactional
    public ParcelResponseDTO pickupParcel(Long id, ParcelPickupDTO dto) {
        Parcel parcel = getActiveParcel(id);

        if (parcel.getCurrentStatus() != ParcelStatusEnum.READY_FOR_PICKUP) {
            throw new BadRequestException(
                    OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "Parcel is not ready for pickup"
            );
        }

        if (parcel.getPickupDeadline() != null && LocalDateTime.now().isAfter(parcel.getPickupDeadline())) {
            parcel.setCurrentStatus(ParcelStatusEnum.EXPIRED);
            parcelRepository.save(parcel);
            throw new BadRequestException(
                    OwnStatusCodeEnum.INVALID_STATUS_TRANSITION,
                    "Pickup deadline already expired"
            );
        }

        if (parcel.getPickupCode() == null || !parcel.getPickupCode().equals(dto.getPickupCode())) {
            throw new BadRequestException(
                    OwnStatusCodeEnum.INVALID_PICKUP_CODE,
                    "Invalid pickup code"
            );
        }

        parcel.setPickedUpAt(LocalDateTime.now());
        parcel.setCurrentStatus(ParcelStatusEnum.PICKED_UP);

        if (parcel.getTargetApm() != null && parcel.getTargetApm().getCurrentLoad() > 0) {
            parcel.getTargetApm().setCurrentLoad(parcel.getTargetApm().getCurrentLoad() - 1);
        }

        Parcel saved = parcelRepository.save(parcel);

        trackingService.createSystemTracking(
                saved,
                TrackingEventTypeEnum.PICKED_UP,
                "Parcel picked up from APM",
                dto.getPerformedBy(),
                saved.getTargetApm()
        );

        notificationService.createNotification(
                saved.getSender(),
                saved,
                NotificationTypeEnum.PICKUP_CONFIRMED,
                "Parcel picked up",
                "Parcel " + saved.getParcelNumber() + " was picked up by the receiver."
        );

        auditLogService.log(
                "PARCEL",
                saved.getId(),
                AuditActionEnum.PICKUP,
                dto.getPerformedBy(),
                "Parcel picked up using pickup code"
        );

        return parcelMapper.toDTO(saved);
    }

    @Transactional
    public void deleteParcel(Long id) {
        Parcel parcel = getActiveParcel(id);
        parcel.setDeleted(true);
        parcelRepository.save(parcel);
        auditLogService.log("PARCEL", parcel.getId(), AuditActionEnum.DELETE, "system", "Parcel soft-deleted");
    }

    public List<ParcelResponseDTO> getParcelsBySenderEmail(String email) {
        return parcelRepository.findAllBySenderEmailAndDeletedFalse(email)
                .stream()
                .map(parcelMapper::toDTO)
                .toList();
    }

    public List<ParcelResponseDTO> getParcelsByReceiverEmail(String email) {
        return parcelRepository.findAllByReceiverEmailAndDeletedFalse(email)
                .stream()
                .map(parcelMapper::toDTO)
                .toList();
    }

    private Parcel getActiveParcel(Long id) {
        return parcelRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.PARCEL_NOT_FOUND,
                        "Active parcel not found: " + id
                ));
    }

    private Client getActiveClientByEmail(String email, String side) {
        return clientRepository.findByEmailAndStatus(email, ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                        "Active " + side + " not found: " + email
                ));
    }

    private Apm getActiveApm(Long id) {
        return apmRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.APM_NOT_FOUND,
                        "Active APM not found: " + id
                ));
    }

    private void validateSenderReceiver(String senderEmail, String receiverEmail) {
        if (senderEmail.equals(receiverEmail)) {
            throw new BadRequestException(
                    OwnStatusCodeEnum.BAD_REQUEST,
                    "Sender and receiver cannot be the same"
            );
        }
    }

    private String generatePickupCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}
