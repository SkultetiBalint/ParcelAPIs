package org.example.models.dto.ClientDTOs;

import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientResponseDTO {
    Long id;
    String clientName;
    String address;
    String zipcode;
    String city;
    String phone;
    String email;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;

}
