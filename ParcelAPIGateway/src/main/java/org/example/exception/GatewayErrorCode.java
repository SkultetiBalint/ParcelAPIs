package org.example.exception;

import lombok.Getter;

/**
 * A gateway saját hibakódjai. A szerkezet és a számozás megegyezik a ParcelAPI
 * hibakódjaival (docs/03_design/error_handling.md); a 9xxx tartomány a gatewayé.
 */
@Getter
public enum GatewayErrorCode {
    RESOURCE_NOT_FOUND(1000),
    BAD_REQUEST(2000),
    METHOD_NOT_ALLOWED(2008),
    PAYLOAD_TOO_LARGE(2010),
    BACKEND_UNAVAILABLE(9001),
    BACKEND_TIMEOUT(9002),
    INTERNAL_ERROR(9999);

    private final int code;

    GatewayErrorCode(int code) {
        this.code = code;
    }
}
