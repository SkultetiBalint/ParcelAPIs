package org.example.exception;

import lombok.Getter;
import org.example.models.enums.OwnStatusCodeEnum;

/** Ütközés meglévő adattal, pl. duplikált azonosító (HTTP 409). */
@Getter
public class ConflictException extends RuntimeException {

    private final OwnStatusCodeEnum errorCode;

    public ConflictException(OwnStatusCodeEnum errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
