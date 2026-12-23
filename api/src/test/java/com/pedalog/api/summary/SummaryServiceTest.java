package com.pedalog.api.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.pedalog.api.bike.Bike;
import com.pedalog.api.bike.BikeType;
import com.pedalog.api.error.SummaryUnavailableException;
import com.pedalog.api.ride.Ride;
import com.pedalog.api.ride.RideRepository;
import com.pedalog.api.stats.StatsService;
import com.pedalog.api.stats.WeeklyStatsResponse;
import com.pedalog.api.stats.WeeklyStatsResponse.BikeDistance;
import com.pedalog.api.stats.WeeklyStatsResponse.LongestRide;

/** Unit tests for the prompt and the empty week (spec 5.4). The Claude client is a mock. */
@ExtendWith(MockitoExtension.class)
class SummaryServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SATURDAY = LocalDate.of(2026, 12, 19);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);

    @Mock
    private StatsService statsService;

    @Mock
    private RideRepository rideRepository;

    @Mock
    private SummaryClient summaryClient;

    @InjectMocks
    private SummaryService summaryService;

    private void aWeekWithTwoRides() {
        Bike bike = new Bike("Synthetic Road Bike", BikeType.ROAD, null);
        when(statsService.weeklyStats(MONDAY)).thenReturn(new WeeklyStatsResponse(
                MONDAY, SUNDAY, new BigDecimal("98.25"), 245, 1180, 2,
                new LongestRide(2L, SATURDAY, new BigDecimal("68.00")),
                List.of(new BikeDistance(1L, "Synthetic Road Bike", new BigDecimal("98.25")))));
        // Newest first on purpose: the prompt should list rides in date order.
        when(rideRepository.findByDateBetween(MONDAY, SUNDAY)).thenReturn(List.of(
                ride(2L, SATURDAY, "68.00", 175, 880, "Long hilly ride", bike),
                ride(1L, MONDAY, "30.25", 70, 300, null, bike)));
    }

    private static Ride ride(Long id, LocalDate date, String km, int minutes, int elevation, String notes, Bike bike) {
        Ride ride = new Ride(date, new BigDecimal(km), minutes, elevation, notes, bike);
        ReflectionTestUtils.setField(ride, "id", id);
        return ride;
    }

    @Test
    void returnsTheClientsTextWithTheWeeksDates() {
        aWeekWithTwoRides();
        when(summaryClient.summarize(any(), any())).thenReturn("A synthetic summary.");

        assertThat(summaryService.summarizeWeek(MONDAY))
                .isEqualTo(new WeekSummaryResponse(MONDAY, SUNDAY, "A synthetic summary."));
    }

    @Test
    void sendsTheStatsAndEachRideWithItsNotes() {
        aWeekWithTwoRides();
        when(summaryClient.summarize(any(), any())).thenReturn("A synthetic summary.");

        summaryService.summarizeWeek(MONDAY);

        ArgumentCaptor<String> week = ArgumentCaptor.captor();
        verify(summaryClient).summarize(eq(SummaryService.INSTRUCTIONS), week.capture());
        assertThat(week.getValue()).isEqualToNormalizingNewlines("""
                Week: 2026-12-14 to 2026-12-20
                Rides: 2
                Total distance: 98.25 km
                Total moving time: 4 h 5 min
                Total elevation gain: 1180 m
                Longest ride: 68.00 km on Saturday 2026-12-19

                Distance by bike:
                - Synthetic Road Bike: 98.25 km

                Each ride:
                - Monday 2026-12-14: 30.25 km, 1 h 10 min, 300 m of climbing, on Synthetic Road Bike
                - Saturday 2026-12-19: 68.00 km, 2 h 55 min, 880 m of climbing, on Synthetic Road Bike
                  <notes>Long hilly ride</notes>
                """);
    }

    @Test
    void anEmptyWeekGetsAFixedMessageWithoutCallingClaude() {
        when(statsService.weeklyStats(MONDAY)).thenReturn(
                new WeeklyStatsResponse(MONDAY, SUNDAY, BigDecimal.ZERO, 0, 0, 0, null, List.of()));

        assertThat(summaryService.summarizeWeek(MONDAY).summary()).isEqualTo(SummaryService.NO_RIDES);

        verifyNoInteractions(summaryClient, rideRepository);
    }

    @Test
    void passesOnTheClientsFailure() {
        aWeekWithTwoRides();
        when(summaryClient.summarize(any(), any())).thenThrow(new SummaryUnavailableException("Try again."));

        assertThatThrownBy(() -> summaryService.summarizeWeek(MONDAY))
                .isInstanceOf(SummaryUnavailableException.class)
                .hasMessage("Try again.");
    }
}
