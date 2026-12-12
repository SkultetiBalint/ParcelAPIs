package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParcelDeliverToApmDTO {

    @NotNull(message = "Az automata azonosító kötelező")
    @Positive(message = "Érvénytelen automata azonosító")
    private Long apmId;
}
