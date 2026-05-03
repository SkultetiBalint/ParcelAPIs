package org.example.models.dto.ClientDTOs;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.models.enums.ClientRoleEnum;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientCreateDTO {

    @NotBlank(message = "Az ügyfél neve kötelező")
    @Size(min = 2, max = 200, message = "Az ügyfél neve 2-200 karakter között lehet")
    private String clientName;

    @NotBlank(message = "A cím kötelező")
    @Size(min = 4, max = 250, message = "A cím 4-250 karakter között lehet")
    private String address;

    @NotBlank(message = "Az irányítószám kötelező")
    @Pattern(regexp = "^[0-9]{4,10}$", message = "Az irányítószám formátuma érvénytelen")
    private String zipcode;

    @NotBlank(message = "A város kötelező")
    @Size(min = 2, max = 120, message = "A város 2-120 karakter között lehet")
    private String city;

    @NotBlank(message = "A telefonszám kötelező")
    @Pattern(regexp = "^[0-9+]{9,15}$", message = "A telefonszám formátuma érvénytelen")
    private String phone;

    @NotBlank(message = "Az e-mail cím kötelező")
    @Email(message = "Érvénytelen e-mail cím")
    @Size(max = 200, message = "Az e-mail legfeljebb 200 karakter lehet")
    private String email;

    private ClientRoleEnum role;
}
