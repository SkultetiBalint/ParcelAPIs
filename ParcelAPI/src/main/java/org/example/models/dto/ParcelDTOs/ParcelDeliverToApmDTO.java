package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelDeliverToApmDTO {

    @NotNull(message = "Az automata azonosító kötelező")
    @Positive(message = "Érvénytelen automata azonosító")
    private Long apmId;

    @NotBlank(message = "A művelet végrehajtója kötelező")
    @Size(min = 2, max = 100, message = "A felhasználónév 2-100 karakter között lehet")
    private String performedBy;
}
