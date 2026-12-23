package com.pedalog.api.seed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.pedalog.api.bike.BikeRepository;
import com.pedalog.api.ride.RideRepository;

/**
 * The seeder runs under the local profile (the default when no profile is chosen). It gets its own
 * in-memory database ({@code @AutoConfigureTestDatabase}), so the demo data never shows up in
 * other tests, whatever order the classes run in.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("local")
@AutoConfigureTestDatabase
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
