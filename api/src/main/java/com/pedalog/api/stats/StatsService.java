package com.pedalog.api.stats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pedalog.api.ride.Ride;
import com.pedalog.api.ride.RideRepository;
import com.pedalog.api.stats.WeeklyStatsResponse.BikeDistance;
import com.pedalog.api.stats.WeeklyStatsResponse.LongestRide;

@Service
@Transactional(readOnly = true)
public class StatsService {

    private final RideRepository rideRepository;

    public StatsService(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    /**
     * Totals for the seven days that start on {@code weekStart} (both ends included).
     */
    public WeeklyStatsResponse weeklyStats(LocalDate weekStart) {
        var weekEnd = weekStart.plusDays(6);
        var rides = rideRepository.findByDateBetween(weekStart, weekEnd);
        var totalDistanceKm = BigDecimal.ZERO;
        var totalMovingTimeMinutes = 0;
        var totalElevationM = 0;
        LongestRide longestRideSoFar = null;
        Map<Long, BikeDistance> distanceByBike = new HashMap<>();
        for (Ride ride : rides) {
            var rideId = ride.getId();
            var rideDate = ride.getDate();
            var rideDistanceKm = ride.getDistanceKm();
            var rideBike = ride.getBike();
            var bikeId = rideBike.getId();
            var bikeName = rideBike.getName();
            totalDistanceKm = totalDistanceKm.add(rideDistanceKm);
            totalMovingTimeMinutes += ride.getMovingTimeMinutes();
            totalElevationM += ride.getElevationGainM();

            if (longestRideSoFar == null || rideDistanceKm.compareTo(longestRideSoFar.distanceKm()) > 0) {
                longestRideSoFar = new LongestRide(rideId, rideDate, rideDistanceKm);
            }

            if (!distanceByBike.containsKey(bikeId)) {
                distanceByBike.put(
                        bikeId,
                        new BikeDistance(bikeId, bikeName, rideDistanceKm));
            } else {
                distanceByBike.put(
                        bikeId,
                        new BikeDistance(bikeId, bikeName, distanceByBike.get(bikeId).distanceKm().add(rideDistanceKm)));
            }
        }
        var rideCount = rides.size();
        List<BikeDistance> bikeDistances = new ArrayList<>(distanceByBike.values());
        bikeDistances.sort((a, b) -> b.distanceKm().compareTo(a.distanceKm()));

        return new WeeklyStatsResponse(
                weekStart,
                weekEnd,
                totalDistanceKm,
                totalMovingTimeMinutes,
                totalElevationM,
                rideCount,
                longestRideSoFar,
                bikeDistances);
    }
}
