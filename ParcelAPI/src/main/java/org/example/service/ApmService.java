package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.exception.BadRequestException;
import org.example.exception.ConflictException;
import org.example.exception.NotFoundException;
import org.example.models.dto.ApmDTOs.ApmCreateDTO;
import org.example.models.dto.ApmDTOs.ApmResponseDTO;
import org.example.models.entity.Apm;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.repository.ApmRepository;
import org.example.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Automaták kezelése. Létrehozás és aktiválás/inaktiválás csak ADMIN szerepkörrel.
 */
@Service
@RequiredArgsConstructor
public class ApmService {

    private final ApmRepository apmRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<ApmResponseDTO> getAllApms() {
        return apmRepository.findAllByOrderByApmCodeAsc().stream()
                .map(ApmService::toDto)
                .toList();
    }

    @Transactional
    public ApmResponseDTO createApm(ApmCreateDTO dto, AppUserPrincipal actor) {
        if (apmRepository.existsByApmCode(dto.getApmCode())) {
            throw new ConflictException(OwnStatusCodeEnum.CONFLICT,
                    "Ez az automata kód már létezik: " + dto.getApmCode());
        }
        Apm apm = new Apm();
        apm.setApmCode(dto.getApmCode());
        apm.setName(dto.getName());
        apm.setAddress(dto.getAddress());
        apm.setZipcode(dto.getZipcode());
        apm.setCity(dto.getCity());
        apm.setCapacity(dto.getCapacity());
        apm.setCurrentLoad(0);
        apm.setActive(true);
        Apm saved = apmRepository.save(apm);
        auditLogService.log(AuditLogService.ENTITY_APM, saved.getId(), AuditActionEnum.CREATE,
                actor.getUsername(), "Automata létrehozva: " + saved.getApmCode());
        return toDto(saved);
    }

    /**
     * Aktiválás vagy inaktiválás. Inaktiválni csak üres automatát lehet, hogy a
     * benne lévő csomagok átvétele ne akadjon el.
     */
    @Transactional
    public ApmResponseDTO setActive(Long id, boolean active, AppUserPrincipal actor) {
        Apm apm = apmRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(OwnStatusCodeEnum.APM_NOT_FOUND,
                        "Az automata nem található."));
        if (apm.isActive() == active) {
            return toDto(apm);
        }
        if (!active && apm.getCurrentLoad() > 0) {
            throw new BadRequestException(OwnStatusCodeEnum.BAD_REQUEST,
                    "Az automata nem inaktiválható, amíg csomag van benne (jelenleg "
                            + apm.getCurrentLoad() + " db).");
        }
        apm.setActive(active);
        auditLogService.log(AuditLogService.ENTITY_APM, apm.getId(),
                active ? AuditActionEnum.ACTIVATE : AuditActionEnum.DEACTIVATE,
                actor.getUsername(), (active ? "Aktiválva: " : "Inaktiválva: ") + apm.getApmCode());
        return toDto(apm);
    }

    static ApmResponseDTO toDto(Apm apm) {
        return ApmResponseDTO.builder()
                .id(apm.getId())
                .apmCode(apm.getApmCode())
                .name(apm.getName())
                .address(apm.getAddress())
                .zipcode(apm.getZipcode())
                .city(apm.getCity())
                .capacity(apm.getCapacity())
                .currentLoad(apm.getCurrentLoad())
                .active(apm.isActive())
                .build();
    }
}
