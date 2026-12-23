package com.pedalog.api.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;

import com.pedalog.api.bike.Bike;
import com.pedalog.api.bike.BikeRepository;
import com.pedalog.api.bike.BikeType;
import com.pedalog.api.ride.Ride;
import com.pedalog.api.ride.RideRepository;

/**
 * {@code POST /api/stats/weekly/summary} through the real stack, with only the Claude client mocked.
 * Checks that the bike names load even though no transaction is open around the whole call.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WeekSummaryApiTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    @LocalServerPort
    private int port;

    @Autowired
    private BikeRepository bikeRepository;

    @Autowired
    private RideRepository rideRepository;

    @MockitoBean
    private SummaryClient summaryClient;

    @AfterEach
    void cleanUp() {
        rideRepository.deleteAll();
        bikeRepository.deleteAll();
    }

    @Test
    void summarizesASavedWeek() {
        Bike bike = bikeRepository.save(new Bike("Synthetic Gravel Bike", BikeType.GRAVEL, null));
        rideRepository.save(new Ride(MONDAY, new BigDecimal("41.00"), 142, 720, "Forest gravel, muddy", bike));
        when(summaryClient.summarize(any(), contains("on Synthetic Gravel Bike"))).thenReturn("A synthetic summary.");

        String body = RestClient.create("http://localhost:" + port).post()
                .uri("/api/stats/weekly/summary?weekStart=2026-12-14")
                .retrieve()
                .body(String.class);

        assertThat(body).contains("\"summary\":\"A synthetic summary.\"");
    }
}
