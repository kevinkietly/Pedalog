package com.pedalog.api.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.pedalog.api.bike.Bike;
import com.pedalog.api.bike.BikeType;
import com.pedalog.api.ride.Ride;
import com.pedalog.api.ride.RideRepository;
import com.pedalog.api.stats.WeeklyStatsResponse.BikeDistance;

/**
 * Unit tests for the weekly stats arithmetic (spec 5.2). The repository is a Mockito mock, so no
 * database or Spring context is involved: the service gets a fixed list of rides and the tests
 * check what it adds up.
 */
@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    /** A Monday. */
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);

    @Mock
    private RideRepository rideRepository;

    @InjectMocks
    private StatsService statsService;

    private final Bike roadBike = bike(1L, "Synthetic Road Bike", BikeType.ROAD);
    private final Bike gravelBike = bike(2L, "Synthetic Gravel Bike", BikeType.GRAVEL);

    /** Bike ids come from the database, so unit tests set them by hand. */
    private static Bike bike(Long id, String name, BikeType type) {
        Bike bike = new Bike(name, type, null);
        ReflectionTestUtils.setField(bike, "id", id);
        return bike;
    }

    private static Ride ride(Long id, LocalDate date, String km, int minutes, int elevation, Bike bike) {
        Ride ride = new Ride(date, new BigDecimal(km), minutes, elevation, "Synthetic ride", bike);
        ReflectionTestUtils.setField(ride, "id", id);
        return ride;
    }

    @Test
    void asksTheRepositoryForTheSevenDaysFromWeekStart() {
        when(rideRepository.findByDateBetween(MONDAY, SUNDAY)).thenReturn(List.of());

        statsService.weeklyStats(MONDAY);

        verify(rideRepository).findByDateBetween(MONDAY, SUNDAY);
    }

    @Test
    void emptyWeekReturnsZerosAnEmptyListAndNoLongestRide() {
        when(rideRepository.findByDateBetween(MONDAY, SUNDAY)).thenReturn(List.of());

        WeeklyStatsResponse stats = statsService.weeklyStats(MONDAY);

        assertThat(stats.weekStart()).isEqualTo(MONDAY);
        assertThat(stats.weekEnd()).isEqualTo(SUNDAY);
        assertThat(stats.totalDistanceKm()).isEqualByComparingTo("0");
        assertThat(stats.totalMovingTimeMinutes()).isZero();
        assertThat(stats.totalElevationM()).isZero();
        assertThat(stats.rideCount()).isZero();
        assertThat(stats.longestRide()).isNull();
        assertThat(stats.distanceByBike()).isEmpty();
    }

    @Test
    void addsUpDistanceTimeElevationAndCount() {
        when(rideRepository.findByDateBetween(MONDAY, SUNDAY)).thenReturn(List.of(
                ride(10L, MONDAY, "30.25", 70, 300, roadBike),
                ride(11L, MONDAY.plusDays(2), "44.50", 120, 650, gravelBike),
                ride(12L, SUNDAY, "68.00", 175, 880, roadBike)));

        WeeklyStatsResponse stats = statsService.weeklyStats(MONDAY);

        assertThat(stats.totalDistanceKm()).isEqualByComparingTo("142.75");
        assertThat(stats.totalMovingTimeMinutes()).isEqualTo(365);
        assertThat(stats.totalElevationM()).isEqualTo(1830);
        assertThat(stats.rideCount()).isEqualTo(3);
    }

    @Test
    void longestRideIsTheOneWithTheMostDistance() {
        when(rideRepository.findByDateBetween(MONDAY, SUNDAY)).thenReturn(List.of(
                ride(10L, MONDAY, "30.25", 70, 300, roadBike),
                ride(12L, MONDAY.plusDays(5), "68.00", 175, 880, roadBike),
                ride(11L, MONDAY.plusDays(2), "44.50", 120, 650, gravelBike)));

        WeeklyStatsResponse stats = statsService.weeklyStats(MONDAY);

        assertThat(stats.longestRide()).isNotNull();
        assertThat(stats.longestRide().id()).isEqualTo(12L);
        assertThat(stats.longestRide().date()).isEqualTo(MONDAY.plusDays(5));
        assertThat(stats.longestRide().distanceKm()).isEqualByComparingTo("68.00");
    }

    @Test
    void distanceByBikeHasOneEntryPerBikeLongestFirst() {
        when(rideRepository.findByDateBetween(MONDAY, SUNDAY)).thenReturn(List.of(
                ride(10L, MONDAY, "30.00", 70, 300, roadBike),
                ride(11L, MONDAY.plusDays(2), "44.50", 120, 650, gravelBike),
                ride(12L, SUNDAY, "68.00", 175, 880, roadBike)));

        WeeklyStatsResponse stats = statsService.weeklyStats(MONDAY);

        assertThat(stats.distanceByBike())
                .extracting(BikeDistance::bikeId, BikeDistance::bikeName)
                .containsExactly(
                        tuple(1L, "Synthetic Road Bike"),
                        tuple(2L, "Synthetic Gravel Bike"));
        assertThat(stats.distanceByBike().get(0).distanceKm()).isEqualByComparingTo("98.00");
        assertThat(stats.distanceByBike().get(1).distanceKm()).isEqualByComparingTo("44.50");
    }

    @Test
    void aWeekCanStartOnAnyDay() {
        // Week-start rule (spec 9.2): the API counts seven days from whatever date it is given.
        LocalDate wednesday = LocalDate.of(2026, 12, 16);
        LocalDate tuesdayAfter = LocalDate.of(2026, 12, 22);
        when(rideRepository.findByDateBetween(wednesday, tuesdayAfter)).thenReturn(List.of());

        WeeklyStatsResponse stats = statsService.weeklyStats(wednesday);

        assertThat(stats.weekStart()).isEqualTo(wednesday);
        assertThat(stats.weekEnd()).isEqualTo(tuesdayAfter);
    }
}
