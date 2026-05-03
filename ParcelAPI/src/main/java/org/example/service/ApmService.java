package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.exception.BadRequestException;
import org.example.exception.NotFoundException;
import org.example.models.dto.ApmDTOs.ApmCreateDTO;
import org.example.models.dto.ApmDTOs.ApmResponseDTO;
import org.example.models.entity.Apm;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.repository.ApmRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ApmService {

    private final ApmRepository apmRepository;
    private final AuditLogService auditLogService;

    public List<ApmResponseDTO> getAllApms() {
        return apmRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ApmResponseDTO createApm(ApmCreateDTO dto, String performedBy) {
        apmRepository.findByApmCode(dto.getApmCode()).ifPresent(existing -> {
            throw new BadRequestException(
                    OwnStatusCodeEnum.BAD_REQUEST,
                    "APM code already exists: " + dto.getApmCode()
            );
        });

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
        auditLogService.log("APM", saved.getId(), AuditActionEnum.CREATE, performedBy, "APM created: " + saved.getApmCode());
        return toDto(saved);
    }

    /**
     * Aktív / inaktív állapot váltás. Inaktiválás csak akkor engedélyezett,
     * ha az automata üres (nincs benne csomag).
     */
    @Transactional
    public ApmResponseDTO setActive(Long id, boolean active, String performedBy) {
        Apm apm = apmRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.APM_NOT_FOUND,
                        "APM not found: " + id
                ));

        if (apm.isActive() == active) {
            return toDto(apm);
        }

        if (!active && apm.getCurrentLoad() != null && apm.getCurrentLoad() > 0) {
            throw new BadRequestException(
                    OwnStatusCodeEnum.BAD_REQUEST,
                    "Az automata nem inaktiválható, amíg csomagok vannak benne (jelenleg " + apm.getCurrentLoad() + " db)."
            );
        }

        apm.setActive(active);
        Apm saved = apmRepository.save(apm);

        auditLogService.log(
                "APM",
                saved.getId(),
                active ? AuditActionEnum.UPDATE : AuditActionEnum.UPDATE,
                performedBy,
                active
                        ? "APM aktiválva: " + saved.getApmCode()
                        : "APM inaktiválva: " + saved.getApmCode()
        );

        return toDto(saved);
    }

    private ApmResponseDTO toDto(Apm apm) {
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
