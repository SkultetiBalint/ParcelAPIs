package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.ParcelSizeCategoryEnum;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelUpdateDTO {

    @NotNull(message = "A csomag azonosító kötelező")
    @Positive(message = "Érvénytelen csomag azonosító")
    private Long id;

    @Pattern(regexp = "^PCL-[A-Z0-9-]{3,30}$", message = "A csomagszám formátuma érvénytelen")
    private String parcelNumber;

    @Email(message = "Érvénytelen feladó e-mail cím")
    private String senderEmail;

    @Email(message = "Érvénytelen címzett e-mail cím")
    private String receiverEmail;

    @Positive(message = "Érvénytelen automata azonosító")
    private Long targetApmId;

    @DecimalMin(value = "0.01", message = "A súly nagyobb kell legyen, mint 0")
    @DecimalMax(value = "50.00", message = "A súly nem haladhatja meg az 50 kg-ot")
    private BigDecimal weight;

    private ParcelSizeCategoryEnum sizeCategory;
}
