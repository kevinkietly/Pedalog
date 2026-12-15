package com.pedalog.api.ride;

import java.math.BigDecimal;
import java.time.LocalDate;

/** What the API returns for a ride. Carries the bike's name so lists need no second request. */
public record RideResponse(
        Long id,
        LocalDate date,
        BigDecimal distanceKm,
        int movingTimeMinutes,
        int elevationGainM,
        String notes,
        Long bikeId,
        String bikeName) {

    static RideResponse from(Ride ride) {
        return new RideResponse(
                ride.getId(),
                ride.getDate(),
                ride.getDistanceKm(),
                ride.getMovingTimeMinutes(),
                ride.getElevationGainM(),
                ride.getNotes(),
                ride.getBike().getId(),
                ride.getBike().getName());
    }
}
