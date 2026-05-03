package org.example.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDTO {

    /** HTTP státusz kód (pl. 400, 404, 500). */
    private Integer httpStatusCode;

    /** Saját, részletes alkalmazás-szintű hibakód. */
    private Integer ownStatusCode;

    /** Felhasználónak szóló hibaüzenet. */
    private String message;

    /** Hiba bekövetkezésének időpontja. */
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    /** Az a végpont, ahol a hiba történt. */
    private String path;

    /** Mezőszintű validációs hibák listája. */
    private List<FieldErrorDTO> fieldErrors;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldErrorDTO {
        private String field;
        private Object rejectedValue;
        private String message;
    }
}
