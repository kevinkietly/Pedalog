package com.pedalog.api.stats;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

import com.pedalog.api.bike.Bike;
import com.pedalog.api.bike.BikeRepository;
import com.pedalog.api.bike.BikeType;
import com.pedalog.api.ride.Ride;
import com.pedalog.api.ride.RideRepository;

/**
 * End-to-end check of {@code GET /api/stats/weekly} through the real stack (HTTP, service, JPA,
 * H2): the week's edges are included, the days just outside it are not, and the bike names
 * come back even though open-in-view is off.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WeeklyStatsApiTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    @LocalServerPort
    private int port;

    @Autowired
    private BikeRepository bikeRepository;

    @Autowired
    private RideRepository rideRepository;

    @AfterEach
    void cleanUp() {
        rideRepository.deleteAll();
        bikeRepository.deleteAll();
    }

    private ResponseEntity<String> getWeek(String weekStart) {
        return RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> { })
                .build()
                .get().uri("/api/stats/weekly?weekStart={weekStart}", weekStart)
                .retrieve().toEntity(String.class);
    }

    private void saveRide(LocalDate date, String km, Bike bike) {
        rideRepository.save(new Ride(date, new BigDecimal(km), 60, 100, "Synthetic ride", bike));
    }

    @Test
    void countsTheFirstAndLastDayButNotTheDaysOutside() {
        Bike road = bikeRepository.save(new Bike("Synthetic Road Bike", BikeType.ROAD, null));
        saveRide(MONDAY.minusDays(1), "11.00", road);   // Sunday before: outside
        saveRide(MONDAY, "20.00", road);                // first day: inside
        saveRide(MONDAY.plusDays(6), "30.50", road);    // last day: inside
        saveRide(MONDAY.plusDays(7), "13.00", road);    // Monday after: outside

        ResponseEntity<String> response = getWeek("2026-12-14");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains(
                "\"weekEnd\":\"2026-12-20\"",
                "\"rideCount\":2",
                "\"totalDistanceKm\":50.50",
                "\"bikeName\":\"Synthetic Road Bike\"");
    }

    @Test
    void anEmptyWeekIs200NotA404() {
        ResponseEntity<String> response = getWeek("2026-12-14");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"rideCount\":0", "\"longestRide\":null", "\"distanceByBike\":[]");
    }
}
