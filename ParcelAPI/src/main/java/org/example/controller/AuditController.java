package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.models.dto.AuditDTOs.AuditLogResponseDTO;
import org.example.service.AuditLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditLogService auditLogService;

    @GetMapping
    public List<AuditLogResponseDTO> getAuditLogs(
            @RequestParam String entityType,
            @RequestParam Long entityId
    ) {
        return auditLogService.getLogsForEntity(entityType, entityId);
    }

    @GetMapping("/parcel/{parcelId}")
    public List<AuditLogResponseDTO> getParcelLogs(@PathVariable Long parcelId) {
        return auditLogService.getLogsForEntity("PARCEL", parcelId);
    }
}
