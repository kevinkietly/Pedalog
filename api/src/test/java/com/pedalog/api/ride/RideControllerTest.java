package com.pedalog.api.ride;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.pedalog.api.error.ResourceNotFoundException;

@WebMvcTest(RideController.class)
class RideControllerTest {

    private static final RideResponse RIDE = new RideResponse(
            5L, LocalDate.of(2026, 12, 14), new BigDecimal("42.50"), 95, 480, "Synthetic ride", 1L,
            "Synthetic Road Bike");

    private static final String VALID_BODY = """
            {"date": "2026-12-14", "distanceKm": 42.5, "movingTimeMinutes": 95,
             "elevationGainM": 480, "notes": "Synthetic ride", "bikeId": 1}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RideService rideService;

    @Test
    void listReturnsRides() throws Exception {
        when(rideService.findAll()).thenReturn(List.of(RIDE));

        mockMvc.perform(get("/api/rides"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].date").value("2026-12-14"))
                .andExpect(jsonPath("$[0].distanceKm").value(42.5))
                .andExpect(jsonPath("$[0].bikeName").value("Synthetic Road Bike"));
    }

    @Test
    void getUnknownRideReturns404ProblemDetail() throws Exception {
        when(rideService.findById(99L)).thenThrow(new ResourceNotFoundException("Ride", 99L));

        mockMvc.perform(get("/api/rides/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Ride 99 was not found"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(rideService.create(any(RideRequest.class))).thenReturn(RIDE);

        mockMvc.perform(post("/api/rides").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/rides/5")))
                .andExpect(jsonPath("$.movingTimeMinutes").value(95));
    }

    @Test
    void createWithInvalidFieldsReturns400WithOneErrorPerField() throws Exception {
        String futureDate = LocalDate.now().plusDays(2).toString();

        mockMvc.perform(post("/api/rides")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "%s", "distanceKm": -3, "movingTimeMinutes": 0,
                                 "elevationGainM": -1}
                                """.formatted(futureDate)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.date").exists())
                .andExpect(jsonPath("$.errors.distanceKm").exists())
                .andExpect(jsonPath("$.errors.movingTimeMinutes").exists())
                .andExpect(jsonPath("$.errors.elevationGainM").exists())
                .andExpect(jsonPath("$.errors.bikeId").exists());

        verifyNoInteractions(rideService);
    }

    @Test
    void createWithMalformedDateReturns400() throws Exception {
        mockMvc.perform(post("/api/rides")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("2026-12-14", "14/12/2026")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void createWithUnknownBikeReturns404() throws Exception {
        when(rideService.create(any(RideRequest.class))).thenThrow(new ResourceNotFoundException("Bike", 1L));

        mockMvc.perform(post("/api/rides").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Bike 1 was not found"));
    }

    @Test
    void updateReturnsTheUpdatedRide() throws Exception {
        when(rideService.update(eq(5L), any(RideRequest.class))).thenReturn(RIDE);

        mockMvc.perform(put("/api/rides/5").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/rides/5")).andExpect(status().isNoContent());
    }
}
