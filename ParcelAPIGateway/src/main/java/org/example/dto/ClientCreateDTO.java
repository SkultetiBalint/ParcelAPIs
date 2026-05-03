package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientCreateDTO {
    private String clientName;
    private String address;
    private String zipcode;
    private String city;
    private String phone;
    private String email;
    private String role;
}
