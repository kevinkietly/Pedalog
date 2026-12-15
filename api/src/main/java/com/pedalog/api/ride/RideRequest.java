package com.pedalog.api.ride;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Body of POST and PUT /api/rides. */
public record RideRequest(
        @NotNull @PastOrPresent LocalDate date,
        @NotNull @Positive @Digits(integer = 4, fraction = 2) BigDecimal distanceKm,
        @NotNull @Positive Integer movingTimeMinutes,
        @NotNull @PositiveOrZero Integer elevationGainM,
        @Size(max = 1000) String notes,
        @NotNull Long bikeId) {
}
