package org.example.exception;

import lombok.Getter;
import org.example.models.enums.OwnStatusCodeEnum;

@Getter
public class BadRequestException extends RuntimeException {

    private final OwnStatusCodeEnum errorCode;

    public BadRequestException(OwnStatusCodeEnum errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
