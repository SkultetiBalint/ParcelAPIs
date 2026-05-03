package org.example.models.dto.ClientDTOs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.ClientRoleEnum;
import org.example.models.enums.ClientStatusEnum;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientResponseDTO {
    private Long id;
    private String clientName;
    private String address;
    private String zipcode;
    private String city;
    private String phone;
    private String email;
    private ClientStatusEnum status;
    private ClientRoleEnum role;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
