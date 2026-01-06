package org.example.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exception.BadRequestException;
import org.example.exception.NotFoundException;
import org.example.mapper.ParcelMapper;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.models.entity.Client;
import org.example.models.entity.Parcel;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.repository.ClientRepository;
import org.example.models.repository.ParcelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class ParcelService {

    private final ParcelRepository parcelRepository;
    private final ClientRepository clientRepository;
    private final ParcelMapper parcelMapper;

    public List<ParcelResponseDTO> getAllParcels() {
        log.info("Fetching all active parcels");

        return parcelRepository.findAllByDeletedFalse()
                .stream()
                .map(parcelMapper::toDTO)
                .toList();
    }

    public ParcelResponseDTO getParcelById(Long id) {
        log.info("Fetching parcel with id: {}", id);

        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    log.warn("Parcel not found with id: {}", id);
                    return new NotFoundException(
                            OwnStatusCodeEnum.PARCEL_NOT_FOUND,
                            "Parcel not found: " + id
                    );
                });

        return parcelMapper.toDTO(parcel);
    }

    @Transactional
    public ParcelResponseDTO createParcel(ParcelCreateDTO dto) {
        log.info("Creating parcel: {}", dto.getParcelNumber());

        if (dto.getSenderEmail().equals(dto.getReceiverEmail())) {
            throw new BadRequestException(
                    OwnStatusCodeEnum.BAD_REQUEST,
                    "Sender and receiver cannot be the same"
            );
        }

        Parcel parcel = parcelMapper.toEntity(dto);

        Client sender = clientRepository.findByEmailAndStatus(dto.getSenderEmail(), ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> {
                    log.warn("Sender not found: {}", dto.getSenderEmail());
                    return new NotFoundException(
                            OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                            "Active sender not found: " + dto.getSenderEmail()
                    );
                });

        Client receiver = clientRepository.findByEmailAndStatus(dto.getReceiverEmail(), ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> {
                    log.warn("Receiver not found: {}", dto.getReceiverEmail());
                    return new NotFoundException(
                            OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                            "Active receiver not found: " + dto.getReceiverEmail()
                    );
                });

        parcel.setSender(sender);
        parcel.setReceiver(receiver);
        parcel.setDeleted(false);

        Parcel saved = parcelRepository.save(parcel);

        log.info("Parcel created with id: {}", saved.getId());
        return parcelMapper.toDTO(saved);
    }

    @Transactional
    public ParcelResponseDTO updateParcel(ParcelUpdateDTO dto) {
        log.info("Updating parcel with id: {}", dto.getId());

        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(dto.getId())
                .orElseThrow(() -> {
                    log.warn("Parcel not found for update: {}", dto.getId());
                    return new NotFoundException(
                            OwnStatusCodeEnum.PARCEL_NOT_FOUND,
                            "Active parcel not found: " + dto.getId()
                    );
                });

        parcelMapper.updateEntity(dto, parcel);

        if (dto.getSenderEmail() != null) {
            Client sender = clientRepository.findByEmailAndStatus(dto.getSenderEmail(), ClientStatusEnum.ACTIVE)
                    .orElseThrow(() -> new NotFoundException(
                            OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                            "Active sender not found: " + dto.getSenderEmail()
                    ));
            parcel.setSender(sender);
        }

        if (dto.getReceiverEmail() != null) {
            Client receiver = clientRepository.findByEmailAndStatus(dto.getReceiverEmail(), ClientStatusEnum.ACTIVE)
                    .orElseThrow(() -> new NotFoundException(
                            OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                            "Active receiver not found: " + dto.getReceiverEmail()
                    ));
            parcel.setReceiver(receiver);
        }

        log.info("Parcel updated with id: {}", dto.getId());
        return parcelMapper.toDTO(parcelRepository.save(parcel));
    }

    @Transactional
    public void deleteParcel(Long id) {
        log.warn("Deleting parcel with id: {}", id);

        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.PARCEL_NOT_FOUND,
                        "Active parcel not found: " + id
                ));

        parcel.setDeleted(true);
        parcelRepository.save(parcel);

        log.warn("Parcel soft-deleted: {}", id);
    }

    //2. Alkalmazáshoz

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

}
