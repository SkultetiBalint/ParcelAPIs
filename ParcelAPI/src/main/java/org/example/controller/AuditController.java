package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.AuditDTOs.AuditLogResponseDTO;
import org.example.service.AuditLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Auditnapló")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/audit")
@PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
public class AuditController {

    private final AuditLogService auditLogService;

    @Operation(summary = "Egy entitás auditbejegyzései (ADMIN, OPERATOR)")
    @GetMapping
    public List<AuditLogResponseDTO> getAuditLogs(
            @RequestParam
            @Pattern(regexp = "PARCEL|APM|CLIENT|USER", message = "Ismeretlen entitástípus")
            String entityType,
            @RequestParam Long entityId) {
        return auditLogService.getLogsForEntity(entityType, entityId);
    }
}
