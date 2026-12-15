package com.pedalog.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

/**
 * End-to-end check through the real stack (HTTP, validation, JPA, H2): the rule that a bike with
 * rides cannot be deleted, and that tests start with no seed data.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class BikesAndRidesApiTest {

    @LocalServerPort
    private int port;

    private RestClient client() {
        return RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> { })
                .build();
    }

    private ResponseEntity<String> post(String path, String json) {
        return client().post().uri(path).contentType(MediaType.APPLICATION_JSON).body(json)
                .retrieve().toEntity(String.class);
    }

    private ResponseEntity<String> delete(String path) {
        return client().delete().uri(path).retrieve().toEntity(String.class);
    }

    @Test
    void aBikeWithRidesCannotBeDeletedUntilItsRidesAreGone() {
        assertThat(client().get().uri("/api/bikes").retrieve().body(String.class)).isEqualTo("[]");

        ResponseEntity<String> bike = post("/api/bikes", """
                {"name": "Synthetic Road Bike", "type": "ROAD"}
                """);
        assertThat(bike.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String bikePath = bike.getHeaders().getLocation().getPath();
        String bikeId = bikePath.substring(bikePath.lastIndexOf('/') + 1);

        ResponseEntity<String> ride = post("/api/rides", """
                {"date": "2026-12-01", "distanceKm": 30.25, "movingTimeMinutes": 70,
                 "elevationGainM": 300, "bikeId": %s}
                """.formatted(bikeId));
        assertThat(ride.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(ride.getBody()).contains("\"bikeName\":\"Synthetic Road Bike\"", "\"distanceKm\":30.25");
        String ridePath = ride.getHeaders().getLocation().getPath();

        ResponseEntity<String> blocked = delete(bikePath);
        assertThat(blocked.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(blocked.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);

        assertThat(delete(ridePath).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(delete(bikePath).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(client().get().uri(bikePath).retrieve().toEntity(String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
