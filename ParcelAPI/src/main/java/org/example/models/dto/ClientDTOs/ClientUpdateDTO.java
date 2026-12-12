package org.example.models.dto.ClientDTOs;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Részleges módosítás: csak a kitöltött mezők változnak. Az e-mail nem módosítható,
 * mert a csomagok erre hivatkoznak.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientUpdateDTO {

    @Size(min = 2, max = 200, message = "Az ügyfél neve 2-200 karakter között lehet")
    private String clientName;

    @Size(min = 4, max = 255, message = "A cím 4-255 karakter között lehet")
    private String address;

    @Pattern(regexp = "^[0-9]{4,10}$", message = "Az irányítószám formátuma érvénytelen")
    private String zipcode;

    @Size(min = 2, max = 120, message = "A város 2-120 karakter között lehet")
    private String city;

    @Pattern(regexp = "^\\+?[0-9]{9,15}$", message = "A telefonszám formátuma érvénytelen (pl. +36301234567)")
    private String phone;
}
