package org.example.models.dto.ApmDTOs;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class ApmCreateDTO {

    @NotBlank(message = "Az APM kód kötelező")
    @Pattern(regexp = "^APM-[A-Z0-9-]{2,20}$", message = "Az APM kód formátuma érvénytelen (pl. APM-BP01)")
    private String apmCode;

    @NotBlank(message = "A név kötelező")
    @Size(min = 2, max = 200, message = "A név 2-200 karakter között lehet")
    private String name;

    @NotBlank(message = "A cím kötelező")
    @Size(min = 4, max = 250, message = "A cím 4-250 karakter között lehet")
    private String address;

    @NotBlank(message = "Az irányítószám kötelező")
    @Pattern(regexp = "^[0-9]{4,10}$", message = "Az irányítószám formátuma érvénytelen")
    private String zipcode;

    @NotBlank(message = "A város kötelező")
    @Size(min = 2, max = 120, message = "A város 2-120 karakter között lehet")
    private String city;

    @NotNull(message = "A kapacitás megadása kötelező")
    @Min(value = 1, message = "A kapacitás legalább 1 legyen")
    @Max(value = 1000, message = "A kapacitás legfeljebb 1000 lehet")
    private Integer capacity;
}
