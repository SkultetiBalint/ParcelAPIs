package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelCreateDTO {

    @NotBlank
    private String parcelNumber;
    @NotBlank
    @Email
    private String senderEmail;
    @NotBlank
    @Email
    private String receiverEmail;

}
