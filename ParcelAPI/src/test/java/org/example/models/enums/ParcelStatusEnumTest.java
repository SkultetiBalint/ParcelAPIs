package org.example.models.enums;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class ParcelStatusEnumTest {

    @ParameterizedTest(name = "{0} -> {1}: {2}")
    @CsvSource({
            "REGISTERED, IN_TRANSIT, true",
            "REGISTERED, AT_DEPOT, true",
            "REGISTERED, READY_FOR_PICKUP, true",
            "REGISTERED, PICKED_UP, false",
            "REGISTERED, EXPIRED, false",
            "IN_TRANSIT, AT_DEPOT, true",
            "IN_TRANSIT, READY_FOR_PICKUP, true",
            "IN_TRANSIT, REGISTERED, false",
            "AT_DEPOT, READY_FOR_PICKUP, true",
            "AT_DEPOT, IN_TRANSIT, false",
            "READY_FOR_PICKUP, PICKED_UP, true",
            "READY_FOR_PICKUP, EXPIRED, true",
            "READY_FOR_PICKUP, RETURNED, false",
            "READY_FOR_PICKUP, IN_TRANSIT, false",
            "EXPIRED, RETURNED, true",
            "EXPIRED, PICKED_UP, false",
            "PICKED_UP, RETURNED, false",
            "RETURNED, REGISTERED, false"
    })
    void canTransitionTo_followsTheStateMachine(ParcelStatusEnum from, ParcelStatusEnum to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @Test
    void noStatusCanTransitionToItself() {
        Arrays.stream(ParcelStatusEnum.values())
                .forEach(status -> assertThat(status.canTransitionTo(status)).as(status.name()).isFalse());
    }

    @Test
    void onlyPickedUpAndReturnedAreFinal() {
        assertThat(Arrays.stream(ParcelStatusEnum.values()).filter(ParcelStatusEnum::isFinal))
                .containsExactlyInAnyOrder(ParcelStatusEnum.PICKED_UP, ParcelStatusEnum.RETURNED);
    }

    @Test
    void canTransitionTo_nullIsNeverAllowed() {
        assertThat(ParcelStatusEnum.REGISTERED.canTransitionTo(null)).isFalse();
    }
}
