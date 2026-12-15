package com.pedalog.api.stats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * What {@code GET /api/stats/weekly} returns: totals for the seven days from {@code weekStart} to
 * {@code weekEnd}, both included (spec 5.2).
 *
 * <p>An empty week has zero totals, an empty {@code distanceByBike} list and a {@code null}
 * {@code longestRide}.
 */
public record WeeklyStatsResponse(
        LocalDate weekStart,
        LocalDate weekEnd,
        BigDecimal totalDistanceKm,
        int totalMovingTimeMinutes,
        int totalElevationM,
        int rideCount,
        LongestRide longestRide,
        List<BikeDistance> distanceByBike) {

    /** The week's longest ride by distance. */
    public record LongestRide(Long id, LocalDate date, BigDecimal distanceKm) {
    }

    /** How far one bike went this week. The list is ordered by distance, longest first. */
    public record BikeDistance(Long bikeId, String bikeName, BigDecimal distanceKm) {
    }
}
