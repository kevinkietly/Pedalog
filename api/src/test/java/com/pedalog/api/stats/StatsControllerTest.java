package com.pedalog.api.stats;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

import com.pedalog.api.stats.WeeklyStatsResponse.BikeDistance;
import com.pedalog.api.stats.WeeklyStatsResponse.LongestRide;

/**
 * Web-layer tests for {@code GET /api/stats/weekly} (spec 5.2). Only the controller and the MVC
 * machinery start; {@link StatsService} is a mock, so these tests check HTTP mapping only.
 */
@WebMvcTest(StatsController.class)
class StatsControllerTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatsService statsService;

    @Test
    void returnsTheWeeksStatsAsJson() throws Exception {
        when(statsService.weeklyStats(MONDAY)).thenReturn(new WeeklyStatsResponse(
                MONDAY, SUNDAY, new BigDecimal("142.50"), 365, 1830, 4,
                new LongestRide(12L, LocalDate.of(2026, 12, 19), new BigDecimal("68.00")),
                List.of(new BikeDistance(1L, "Synthetic Road Bike", new BigDecimal("98.00")),
                        new BikeDistance(2L, "Synthetic Gravel Bike", new BigDecimal("44.50")))));

        mockMvc.perform(get("/api/stats/weekly").param("weekStart", "2026-12-14"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.weekStart").value("2026-12-14"))
                .andExpect(jsonPath("$.weekEnd").value("2026-12-20"))
                .andExpect(jsonPath("$.totalDistanceKm").value(142.5))
                .andExpect(jsonPath("$.totalMovingTimeMinutes").value(365))
                .andExpect(jsonPath("$.totalElevationM").value(1830))
                .andExpect(jsonPath("$.rideCount").value(4))
                .andExpect(jsonPath("$.longestRide.id").value(12))
                .andExpect(jsonPath("$.longestRide.date").value("2026-12-19"))
                .andExpect(jsonPath("$.longestRide.distanceKm").value(68.0))
                .andExpect(jsonPath("$.distanceByBike[0].bikeName").value("Synthetic Road Bike"))
                .andExpect(jsonPath("$.distanceByBike[1].distanceKm").value(44.5));
    }

    @Test
    void passesTheParsedDateToTheService() throws Exception {
        when(statsService.weeklyStats(MONDAY)).thenReturn(emptyWeek());

        mockMvc.perform(get("/api/stats/weekly").param("weekStart", "2026-12-14"))
                .andExpect(status().isOk());

        verify(statsService).weeklyStats(MONDAY);
    }

    @Test
    void emptyWeekIs200WithNullLongestRideNot404() throws Exception {
        when(statsService.weeklyStats(MONDAY)).thenReturn(emptyWeek());

        mockMvc.perform(get("/api/stats/weekly").param("weekStart", "2026-12-14"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rideCount").value(0))
                .andExpect(jsonPath("$.longestRide").isEmpty())
                .andExpect(jsonPath("$.distanceByBike").isEmpty());
    }

    @Test
    void missingWeekStartReturns400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/stats/weekly"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(statsService);
    }

    @Test
    void malformedWeekStartReturns400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/stats/weekly").param("weekStart", "14/12/2026"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(statsService);
    }

    private static WeeklyStatsResponse emptyWeek() {
        return new WeeklyStatsResponse(MONDAY, SUNDAY, BigDecimal.ZERO, 0, 0, 0, null, List.of());
    }
}
