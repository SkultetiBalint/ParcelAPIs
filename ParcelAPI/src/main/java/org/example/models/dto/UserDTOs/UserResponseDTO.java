package org.example.models.dto.UserDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.UserRoleEnum;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponseDTO {
    private Long id;
    private String username;
    private UserRoleEnum role;
    private Long clientId;
    private String clientName;
    private boolean enabled;
    private LocalDateTime createdAt;
}
