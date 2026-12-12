package org.example.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PickupCodeGeneratorTest {

    private final PickupCodeGenerator generator = new PickupCodeGenerator();

    @Test
    void codeHasFixedLengthAndUsesUnambiguousAlphabet() {
        for (int i = 0; i < 1_000; i++) {
            String code = generator.generate();
            assertThat(code).hasSize(PickupCodeGenerator.LENGTH).matches("[A-HJ-NP-Z2-9]+");
            assertThat(code).doesNotContain("0", "O", "1", "I");
        }
    }

    @Test
    void codesAreUnique_inPractice() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            codes.add(generator.generate());
        }
        assertThat(codes).hasSize(10_000);
    }
}
