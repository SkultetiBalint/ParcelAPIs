package org.example.models.enums;

import lombok.Getter;

@Getter
public enum OwnStatusCodeEnum {

    CLIENT_NOT_FOUND(1001),
    EVENT_NOT_FOUND(1002),
    PARCEL_NOT_FOUND(1003),
    TRACKING_NOT_FOUND(1004),

    BAD_REQUEST(2000),
    VALIDATION_ERROR(2001),

    INTERNAL_ERROR(9999);

    private final int code;

    OwnStatusCodeEnum(int code) {
        this.code = code;
    }

}
