package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParcelPickupDTO {

    @NotBlank(message = "Az átvételi kód kötelező")
    @Pattern(regexp = "^[A-Za-z0-9]{4,16}$", message = "Az átvételi kód formátuma érvénytelen")
    private String pickupCode;
}
