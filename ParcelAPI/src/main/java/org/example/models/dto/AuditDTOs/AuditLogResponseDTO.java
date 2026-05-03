package org.example.models.dto.AuditDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.AuditActionEnum;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponseDTO {
    private Long id;
    private String entityType;
    private Long entityId;
    private AuditActionEnum action;
    private String performedBy;
    private String details;
    private LocalDateTime createdAt;
}
