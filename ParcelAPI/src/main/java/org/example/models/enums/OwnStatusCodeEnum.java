package org.example.models.enums;

import lombok.Getter;

/**
 * Alkalmazás-szintű hibakódok. A kliens ezek alapján tud hibát megkülönböztetni
 * (a HTTP státusz mellett). Lásd docs/03_design/error_handling.md.
 */
@Getter
public enum OwnStatusCodeEnum {
    RESOURCE_NOT_FOUND(1000),
    CLIENT_NOT_FOUND(1001),
    PARCEL_NOT_FOUND(1003),
    APM_NOT_FOUND(1005),
    NOTIFICATION_NOT_FOUND(1006),
    USER_NOT_FOUND(1007),
    BAD_REQUEST(2000),
    VALIDATION_ERROR(2001),
    INVALID_STATUS_TRANSITION(2002),
    APM_CAPACITY_FULL(2003),
    INVALID_PICKUP_CODE(2004),
    CONFLICT(2005),
    CONCURRENT_MODIFICATION(2006),
    PICKUP_DEADLINE_EXPIRED(2007),
    METHOD_NOT_ALLOWED(2008),
    UNSUPPORTED_MEDIA_TYPE(2009),
    UNAUTHORIZED(3001),
    FORBIDDEN(3002),
    INVALID_CREDENTIALS(3003),
    RATE_LIMITED(3004),
    INTERNAL_ERROR(9999);

    private final int code;

    OwnStatusCodeEnum(int code) {
        this.code = code;
    }
}
