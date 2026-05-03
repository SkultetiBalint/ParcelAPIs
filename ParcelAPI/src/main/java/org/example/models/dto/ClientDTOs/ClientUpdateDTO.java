package org.example.models.dto.ClientDTOs;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.ClientRoleEnum;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientUpdateDTO {

    @NotNull(message = "Az ügyfél azonosító kötelező")
    @Positive(message = "Érvénytelen ügyfél azonosító")
    private Long id;

    @Size(min = 2, max = 200, message = "Az ügyfél neve 2-200 karakter között lehet")
    private String clientName;

    @Size(min = 4, max = 250, message = "A cím 4-250 karakter között lehet")
    private String address;

    @Pattern(regexp = "^[0-9]{4,10}$", message = "Az irányítószám formátuma érvénytelen")
    private String zipcode;

    @Size(min = 2, max = 120, message = "A város 2-120 karakter között lehet")
    private String city;

    @Pattern(regexp = "^[0-9+]{9,15}$", message = "A telefonszám formátuma érvénytelen")
    private String phone;

    private ClientRoleEnum role;
}
