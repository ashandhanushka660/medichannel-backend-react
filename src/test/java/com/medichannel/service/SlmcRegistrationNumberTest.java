package com.medichannel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class SlmcRegistrationNumberTest {

    @Test
    void normalisesAcceptedFormsToTheCanonicalValue() {
        Map<String, String> accepted = Map.of(
                "SLMC-12345", "SLMC-12345",
                "SLMC-01112555", "SLMC-01112555",
                "slmc 01112555", "SLMC-01112555",
                "slmc-12345", "SLMC-12345",
                "SLMC 12345", "SLMC-12345",
                "slmc 12345", "SLMC-12345",
                "12345", "SLMC-12345",
                " SLMC-00001 ", "SLMC-00001"
        );

        accepted.forEach((input, expected) ->
                assertThat(SlmcRegistrationNumber.normalize(input))
                        .as("input: %s", input)
                        .isEqualTo(expected)
        );
    }

    @Test
    void rejectsValuesThatAreNotSupportedSlmcNumbers() {
        String[] rejected = {
                "SLMC-1234",
                "SLMC-123456",
                "SLMC-0111255",
                "SLMC-ABCDE",
                "5467891234566666666666",
                "SLMC 54678912345",
                "not a number",
                "SLMC-"
        };

        for (String input : rejected) {
            assertThatThrownBy(() -> SlmcRegistrationNumber.normalize(input))
                    .as("input: %s", input)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("SLMC-12345");
        }
    }

    @Test
    void reportsValidityWithoutThrowing() {
        assertThat(SlmcRegistrationNumber.isValid("SLMC-10001")).isTrue();
        assertThat(SlmcRegistrationNumber.isValid("SLMC-01112555")).isTrue();
        assertThat(SlmcRegistrationNumber.isValid("10001")).isTrue();
        assertThat(SlmcRegistrationNumber.isValid("SLMC-1")).isFalse();
        assertThat(SlmcRegistrationNumber.isValid(null)).isFalse();
    }
}
