package org.example.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Egységes hibaválasz minden 4xx/5xx esetre (szűrőkből érkező 401/403/429 is).
 * Belső részlet (kivétel osztálya, stack trace) soha nem kerül bele.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDTO {

    /** HTTP státusz kód (pl. 400, 404, 500). */
    private Integer httpStatusCode;

    /** Alkalmazás-szintű hibakód (OwnStatusCodeEnum). */
    private Integer ownStatusCode;

    /** Felhasználónak szóló, magyar nyelvű üzenet. */
    private String message;

    /** A hiba időpontja (UTC). */
    private LocalDateTime timestamp;

    /** A kért útvonal. */
    private String path;

    /** A kérés azonosítója: ezzel kereshető vissza a hiba a logban. */
    private String requestId;

    /** Mezőszintű validációs hibák. */
    private List<FieldErrorDTO> fieldErrors;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldErrorDTO {
        private String field;
        private String message;
    }
}
