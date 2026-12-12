package org.example.models.dto.ClientDTOs;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientCreateDTO {

    @NotBlank(message = "Az ügyfél neve kötelező")
    @Size(min = 2, max = 200, message = "Az ügyfél neve 2-200 karakter között lehet")
    private String clientName;

    @NotBlank(message = "A cím kötelező")
    @Size(min = 4, max = 255, message = "A cím 4-255 karakter között lehet")
    private String address;

    @NotBlank(message = "Az irányítószám kötelező")
    @Pattern(regexp = "^[0-9]{4,10}$", message = "Az irányítószám formátuma érvénytelen")
    private String zipcode;

    @NotBlank(message = "A város kötelező")
    @Size(min = 2, max = 120, message = "A város 2-120 karakter között lehet")
    private String city;

    @NotBlank(message = "A telefonszám kötelező")
    @Pattern(regexp = "^\\+?[0-9]{9,15}$", message = "A telefonszám formátuma érvénytelen (pl. +36301234567)")
    private String phone;

    @NotBlank(message = "Az e-mail cím kötelező")
    @Email(message = "Érvénytelen e-mail cím")
    @Size(max = 255, message = "Az e-mail legfeljebb 255 karakter lehet")
    private String email;
}
