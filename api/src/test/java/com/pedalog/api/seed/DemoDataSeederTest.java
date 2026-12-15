package com.pedalog.api.seed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.pedalog.api.bike.BikeRepository;
import com.pedalog.api.ride.RideRepository;

/** The seeder runs under the local profile (the default when no profile is chosen). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("local")
class DemoDataSeederTest {

    @Autowired
    private BikeRepository bikeRepository;

    @Autowired
    private RideRepository rideRepository;

    @Test
    void seedsSyntheticBikesAndRides() {
        assertThat(bikeRepository.findAll()).hasSize(3).allSatisfy(bike ->
                assertThat(bike.getName()).startsWith("Synthetic"));
        assertThat(rideRepository.count()).isEqualTo(7);
    }
}
