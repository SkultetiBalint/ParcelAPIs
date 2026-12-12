package org.example.exception;

import lombok.Getter;
import org.example.models.enums.OwnStatusCodeEnum;

/**
 * Nem létező (vagy a hívó számára nem látható) erőforrás (HTTP 404).
 * Jogosultság hiányában is ez a kivétel keletkezik, hogy idegen rekord létezése se derüljön ki.
 */
@Getter
public class NotFoundException extends RuntimeException {

    private final OwnStatusCodeEnum errorCode;

    public NotFoundException(OwnStatusCodeEnum errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
