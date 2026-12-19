package com.pedalog.api.stats;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pedalog.api.ride.RideRepository;

// TODO(Kevin): milestone 3. You write this class. StatsServiceTest says what it must do.
//
//  1. Mark the class so Spring creates it as a bean (compare BikeService and RideService).
//  2. Get the repository you need through constructor injection (no @Autowired field).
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
        // TODO(Kevin): replace this with your implementation.
        throw new UnsupportedOperationException("TODO: StatsService.weeklyStats");
    }
}
