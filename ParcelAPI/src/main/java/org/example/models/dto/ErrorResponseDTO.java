package org.example.models.dto;

import lombok.Data;

@Data
public class ErrorResponseDTO {

    private Integer httpStatusCode;
    private Integer ownStatusCode;
    private String message;

}
