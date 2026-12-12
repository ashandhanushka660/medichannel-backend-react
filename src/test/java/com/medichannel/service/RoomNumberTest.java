package com.medichannel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RoomNumberTest {

    @Test
    void acceptsExistingTwoAndThreeDigitRoomIdentifiers() {
        assertThat(RoomNumber.normalize(" r01 ")).isEqualTo("R01");
        assertThat(RoomNumber.normalize("R001")).isEqualTo("R001");
    }

    @Test
    void rejectsArbitraryLongRoomIdentifiers() {
        assertThatThrownBy(() -> RoomNumber.normalize("R12313342"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("R01");
    }
}
