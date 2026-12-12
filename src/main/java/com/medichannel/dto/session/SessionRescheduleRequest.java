package com.medichannel.dto.session;

import java.time.LocalDate;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

public record SessionRescheduleRequest(

        @NotNull
        @FutureOrPresent
        LocalDate sessionDate

) {
}
