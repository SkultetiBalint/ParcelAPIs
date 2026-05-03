package org.example.models.dto.TrackingDTOs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.TrackingEventTypeEnum;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrackingUpdateDTO {

    @NotNull(message = "A csomag azonosító kötelező")
    @Positive(message = "Érvénytelen csomag azonosító")
    private Long parcelId;

    @Positive(message = "Érvénytelen esemény azonosító")
    private Long eventId;

    @Positive(message = "Érvénytelen automata azonosító")
    private Long apmId;

    @NotNull(message = "Az esemény típusa kötelező")
    private TrackingEventTypeEnum eventType;

    @NotBlank(message = "Az esemény leírása kötelező")
    @Size(min = 3, max = 500, message = "Az esemény leírása 3-500 karakter között lehet")
    private String eventDescription;

    @NotBlank(message = "A létrehozó megadása kötelező")
    @Size(min = 2, max = 100, message = "A létrehozó neve 2-100 karakter között lehet")
    private String createdBy;
}
