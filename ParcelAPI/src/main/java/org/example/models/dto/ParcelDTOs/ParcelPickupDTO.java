package org.example.models.dto.ParcelDTOs;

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
public class ParcelPickupDTO {

    @NotBlank(message = "Az átvételi kód kötelező")
    @Pattern(regexp = "^[A-Z0-9]{4,16}$", message = "Az átvételi kód formátuma érvénytelen")
    private String pickupCode;

    @NotBlank(message = "A művelet végrehajtója kötelező")
    @Size(min = 2, max = 100, message = "A felhasználónév 2-100 karakter között lehet")
    private String performedBy;
}
