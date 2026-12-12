package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.ParcelStatusEnum;

/**
 * Szállítási státusz rögzítése (IN_TRANSIT vagy AT_DEPOT). A többi átmenetnek
 * saját végpontja van (deliver-to-apm, pickup, return).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParcelStatusChangeDTO {

    @NotNull(message = "Az új státusz megadása kötelező")
    private ParcelStatusEnum status;
}
