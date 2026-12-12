package org.example.models.enums;

/**
 * Az audit naplóban rögzített művelettípusok.
 */
public enum AuditActionEnum {
    CREATE,
    UPDATE,
    STATUS_CHANGE,
    DELIVER_TO_APM,
    PICKUP,
    EXPIRE,
    RETURN,
    DELETE,
    ACTIVATE,
    DEACTIVATE
}
