package org.example.models.dto.ParcelDTOs;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelUpdateDTO {

    @NotNull
    private Long id;

    private String parcelNumber;
    @Email
    private String senderEmail;
    @Email
    private String receiverEmail;

}
