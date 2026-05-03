package org.example.models.dto.EventDTOs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventUpdateDTO {

    @NotBlank(message = "Az esemény neve kötelező")
    @Size(min = 2, max = 200, message = "Az esemény neve 2-200 karakter között lehet")
    private String eventName;

}
