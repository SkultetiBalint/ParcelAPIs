package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.ParcelSizeCategoryEnum;

import java.math.BigDecimal;

/**
 * Csomag adatainak módosítása kiszállítás előtt (REGISTERED, IN_TRANSIT, AT_DEPOT).
 * Csak a kitöltött mezők változnak. Feladó, címzett és csomagszám nem módosítható.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelUpdateDTO {

    @Positive(message = "Érvénytelen automata azonosító")
    private Long targetApmId;

    @DecimalMin(value = "0.01", message = "A súlynak 0-nál nagyobbnak kell lennie")
    @DecimalMax(value = "50.00", message = "A súly nem haladhatja meg az 50 kg-ot")
    @Digits(integer = 2, fraction = 2, message = "A súly legfeljebb két tizedesjegy pontosságú lehet")
    private BigDecimal weight;

    private ParcelSizeCategoryEnum sizeCategory;
}
