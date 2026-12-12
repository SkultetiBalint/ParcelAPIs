package org.example.models.enums;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * A csomag életciklusának állapotai és a megengedett átmenetek.
 *
 * <pre>
 * REGISTERED -> IN_TRANSIT -> AT_DEPOT -> READY_FOR_PICKUP -> PICKED_UP
 *      |             |                          |
 *      +-------------+------> READY_FOR_PICKUP  +--> EXPIRED -> RETURNED
 * </pre>
 *
 * A kiszállítás (READY_FOR_PICKUP) a REGISTERED, IN_TRANSIT és AT_DEPOT állapotból
 * is megengedett, mert kisebb hálózatokban a köztes lépések elmaradhatnak.
 */
public enum ParcelStatusEnum {
    REGISTERED,
    IN_TRANSIT,
    AT_DEPOT,
    READY_FOR_PICKUP,
    PICKED_UP,
    EXPIRED,
    RETURNED;

    private static final Map<ParcelStatusEnum, Set<ParcelStatusEnum>> TRANSITIONS = Map.of(
            REGISTERED, EnumSet.of(IN_TRANSIT, AT_DEPOT, READY_FOR_PICKUP),
            IN_TRANSIT, EnumSet.of(AT_DEPOT, READY_FOR_PICKUP),
            AT_DEPOT, EnumSet.of(READY_FOR_PICKUP),
            READY_FOR_PICKUP, EnumSet.of(PICKED_UP, EXPIRED),
            PICKED_UP, EnumSet.noneOf(ParcelStatusEnum.class),
            EXPIRED, EnumSet.of(RETURNED),
            RETURNED, EnumSet.noneOf(ParcelStatusEnum.class)
    );

    public boolean canTransitionTo(ParcelStatusEnum target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public boolean isFinal() {
        return TRANSITIONS.get(this).isEmpty();
    }
}
