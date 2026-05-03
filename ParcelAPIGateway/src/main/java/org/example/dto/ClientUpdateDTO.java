package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientUpdateDTO {
    private Long id;
    private String clientName;
    private String address;
    private String zipcode;
    private String city;
    private String phone;
    private String role;
}
