package com.pedalog.api.seed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.pedalog.api.bike.Bike;
import com.pedalog.api.bike.BikeRepository;
import com.pedalog.api.bike.BikeType;
import com.pedalog.api.ride.Ride;
import com.pedalog.api.ride.RideRepository;

/**
 * Seeds a few synthetic bikes and rides for the demo, if there are no bikes yet. Runs only under
 * the {@code local} profile: the default profile (see application.properties), and also switched on
 * in docker-compose.yml. Never runs in tests or under {@code docker} alone. Ride dates are relative to today, so the current and previous weeks always have data.
 */
@Component
@Profile("local")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final BikeRepository bikeRepository;
    private final RideRepository rideRepository;

    public DemoDataSeeder(BikeRepository bikeRepository, RideRepository rideRepository) {
        this.bikeRepository = bikeRepository;
        this.rideRepository = rideRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (bikeRepository.count() > 0) {
            return;
        }

        Bike road = bikeRepository.save(new Bike("Synthetic Road Bike", BikeType.ROAD, "Demo data"));
        Bike gravel = bikeRepository.save(new Bike("Synthetic Gravel Bike", BikeType.GRAVEL, "Demo data"));
        Bike commuter = bikeRepository.save(new Bike("Synthetic Commuter", BikeType.COMMUTER, null));

        LocalDate today = LocalDate.now();
        List<Ride> rides = List.of(
                new Ride(today.minusDays(13), new BigDecimal("52.30"), 118, 640, "Steady endurance loop", road),
                new Ride(today.minusDays(11), new BigDecimal("12.40"), 38, 85, "Commute", commuter),
                new Ride(today.minusDays(9), new BigDecimal("41.00"), 142, 720, "Forest gravel, muddy", gravel),
                new Ride(today.minusDays(6), new BigDecimal("68.00"), 155, 910, "Long hilly ride", road),
                new Ride(today.minusDays(4), new BigDecimal("12.60"), 36, 80, "Commute", commuter),
                new Ride(today.minusDays(2), new BigDecimal("33.50"), 104, 520, "Gravel intervals", gravel),
                new Ride(today, new BigDecimal("25.00"), 55, 210, "Easy spin", road));
        rideRepository.saveAll(rides);

        log.info("Seeded {} synthetic bikes and {} synthetic rides", 3, rides.size());
    }
}
