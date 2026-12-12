package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.models.dto.AuditDTOs.AuditLogResponseDTO;
import org.example.models.entity.AuditLog;
import org.example.models.enums.AuditActionEnum;
import org.example.models.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Audit napló írása és olvasása. A naplóba személyes adat helyett azonosítók kerülnek.
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    public static final String SYSTEM_ACTOR = "system";
    public static final String ENTITY_PARCEL = "PARCEL";
    public static final String ENTITY_APM = "APM";
    public static final String ENTITY_CLIENT = "CLIENT";
    public static final String ENTITY_USER = "USER";

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void log(String entityType, Long entityId, AuditActionEnum action, String performedBy, String details) {
        AuditLog auditLog = new AuditLog();
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setAction(action);
        auditLog.setPerformedBy(performedBy);
        auditLog.setDetails(details);
        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponseDTO> getLogsForEntity(String entityType, Long entityId) {
        return auditLogRepository.findAllByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId)
                .stream()
                .map(log -> AuditLogResponseDTO.builder()
                        .id(log.getId())
                        .entityType(log.getEntityType())
                        .entityId(log.getEntityId())
                        .action(log.getAction())
                        .performedBy(log.getPerformedBy())
                        .details(log.getDetails())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();
    }
}
