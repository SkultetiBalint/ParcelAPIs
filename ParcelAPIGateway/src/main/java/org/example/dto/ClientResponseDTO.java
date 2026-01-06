package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
