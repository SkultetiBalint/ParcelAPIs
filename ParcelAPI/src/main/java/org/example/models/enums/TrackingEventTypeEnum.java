package org.example.models.enums;

/**
 * A csomag nyomkövetési eseményeinek típusai (a státuszátmenetekhez igazodva).
 */
public enum TrackingEventTypeEnum {
    PARCEL_CREATED,
    PARCEL_UPDATED,
    IN_TRANSIT,
    AT_DEPOT,
    READY_FOR_PICKUP,
    PICKED_UP,
    EXPIRED,
    RETURNED
}
