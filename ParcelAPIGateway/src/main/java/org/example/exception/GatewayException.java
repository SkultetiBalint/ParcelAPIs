package org.example.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** A gateway által előállított (nem a backendtől érkező) hiba. */
@Getter
public class GatewayException extends RuntimeException {

    private final HttpStatus status;
    private final GatewayErrorCode errorCode;

    public GatewayException(HttpStatus status, GatewayErrorCode errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}
