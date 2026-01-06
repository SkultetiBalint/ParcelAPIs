package org.example.models.dto.ClientDTOs;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.validator.constraints.Length;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientCreateDTO {

    @NotBlank(message = "Client name can't be null!")
    @Size(message = "Client name must be at least 5 char long but shorter then 200!", min = 5, max = 200)
    private String clientName;
    @NotBlank
    private String address;
    @NotBlank
    private String zipcode;
    @NotBlank
    private String city;
    @NotBlank
    private String phone;
    @NotBlank
    @Email
    private String email;

}
