package org.example.exception;

import lombok.Getter;
import org.example.models.enums.OwnStatusCodeEnum;

@Getter
public class NotFoundException extends RuntimeException {

    private final OwnStatusCodeEnum errorCode;

    public NotFoundException(OwnStatusCodeEnum errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
