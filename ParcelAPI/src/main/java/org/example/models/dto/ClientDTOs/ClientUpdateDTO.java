package org.example.models.dto.ClientDTOs;

import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientUpdateDTO {

    private Long id; //toDO

    private String clientName;
    private String address;
    private String zipcode;
    private String city;
    private String phone;
}
