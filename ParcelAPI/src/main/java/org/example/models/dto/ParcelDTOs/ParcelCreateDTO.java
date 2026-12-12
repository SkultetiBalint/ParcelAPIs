package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
public class ParcelCreateDTO {

    @NotBlank(message = "A csomagszám kötelező")
    @Pattern(regexp = "^PCL-[A-Z0-9-]{3,30}$", message = "A csomagszám formátuma érvénytelen (pl. PCL-ABC123)")
    private String parcelNumber;

    @NotBlank(message = "A feladó e-mail címe kötelező")
    @Email(message = "Érvénytelen feladó e-mail cím")
    @Size(max = 255, message = "Az e-mail legfeljebb 255 karakter lehet")
    private String senderEmail;

    @NotBlank(message = "A címzett e-mail címe kötelező")
    @Email(message = "Érvénytelen címzett e-mail cím")
    @Size(max = 255, message = "Az e-mail legfeljebb 255 karakter lehet")
    private String receiverEmail;

    @NotNull(message = "A cél automata megadása kötelező")
    @Positive(message = "Érvénytelen automata azonosító")
    private Long targetApmId;

    @NotNull(message = "A súly megadása kötelező")
    @DecimalMin(value = "0.01", message = "A súlynak 0-nál nagyobbnak kell lennie")
    @DecimalMax(value = "50.00", message = "A súly nem haladhatja meg az 50 kg-ot")
    @Digits(integer = 2, fraction = 2, message = "A súly legfeljebb két tizedesjegy pontosságú lehet")
    private BigDecimal weight;

    @NotNull(message = "A méret kategória kötelező")
    private ParcelSizeCategoryEnum sizeCategory;
}
