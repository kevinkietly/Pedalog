package com.pedalog.api.stats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pedalog.api.ride.*;
import com.pedalog.api.stats.WeeklyStatsResponse.BikeDistance;
import com.pedalog.api.stats.WeeklyStatsResponse.LongestRide;

// TODO(Kevin): milestone 3. You write this class. StatsServiceTest says what it must do.
//
//  3. Implement weeklyStats: load the week's rides with the repository's date-range query
//     (see RideRepository and spec 5.2), then work out the totals here, in the service.
//
// Run just these tests with:  ./mvnw test -Dtest=StatsServiceTest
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
        HashMap<Long, BikeDistance> distanceByBike = new HashMap<>();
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

            if (longestRideSoFar == null) {
                longestRideSoFar = new WeeklyStatsResponse.LongestRide(rideId, rideDate, rideDistanceKm);
            } else if (rideDistanceKm.compareTo(longestRideSoFar.distanceKm()) > 0) {
                longestRideSoFar = new WeeklyStatsResponse.LongestRide(rideId, rideDate, rideDistanceKm);
            }

            if (!distanceByBike.containsKey(bikeId)) {
                distanceByBike.put(bikeId, new WeeklyStatsResponse.BikeDistance(bikeId, bikeName, rideDistanceKm));
            } else {
                distanceByBike.put(bikeId, new WeeklyStatsResponse.BikeDistance(bikeId, bikeName, distanceByBike.get(bikeId).distanceKm().add(rideDistanceKm)));
            }
        }
        var rideCount = rides.size();
        List<BikeDistance> bikeDistances = new ArrayList<>(distanceByBike.values());
        bikeDistances.sort(new Comparator<BikeDistance>() {
            public int compare(BikeDistance a, BikeDistance b) {
                return b.distanceKm().compareTo(a.distanceKm());
            }
        });

        return new WeeklyStatsResponse(weekStart, weekEnd, totalDistanceKm, totalMovingTimeMinutes, totalElevationM, rideCount, longestRideSoFar, bikeDistances);
    }
}
