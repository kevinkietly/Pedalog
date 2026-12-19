package com.pedalog.api.ride;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import com.pedalog.api.bike.Bike;
import com.pedalog.api.bike.BikeType;

@DataJpaTest
class RideRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private RideRepository rideRepository;

    private Bike persistBike(String name) {
        return entityManager.persist(new Bike(name, BikeType.ROAD, null));
    }

    private Ride persistRide(LocalDate date, String notes, Bike bike) {
        return entityManager.persist(new Ride(date, new BigDecimal("20.00"), 60, 100, notes, bike));
    }

    @Test
    void findAllReturnsNewestFirstWithBikesLoaded() {
        Bike bike = persistBike("Synthetic Road Bike");
        persistRide(LocalDate.of(2026, 12, 1), "oldest", bike);
        persistRide(LocalDate.of(2026, 12, 10), "newest", bike);
        persistRide(LocalDate.of(2026, 12, 5), "middle", bike);
        entityManager.flush();
        entityManager.clear();

        List<Ride> rides = rideRepository.findAllByOrderByDateDescIdDesc();

        assertThat(rides).extracting(Ride::getNotes).containsExactly("newest", "middle", "oldest");
        // The entity graph fetched the bike with the ride, so no lazy proxy is left.
        assertThat(entityManager.getEntityManager().getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(rides.getFirst(), "bike")).isTrue();
        assertThat(rides.getFirst().getBike().getName()).isEqualTo("Synthetic Road Bike");
    }

    @Test
    void ridesOnTheSameDayAreOrderedByNewestId() {
        Bike bike = persistBike("Synthetic Road Bike");
        LocalDate day = LocalDate.of(2026, 12, 3);
        persistRide(day, "morning", bike);
        persistRide(day, "evening", bike);

        assertThat(rideRepository.findAllByOrderByDateDescIdDesc())
                .extracting(Ride::getNotes)
                .containsExactly("evening", "morning");
    }

    @Test
    void existsByBikeIdIsTrueOnlyForBikesWithRides() {
        Bike withRides = persistBike("Synthetic Road Bike");
        Bike withoutRides = persistBike("Synthetic Gravel Bike");
        persistRide(LocalDate.of(2026, 12, 1), null, withRides);

        assertThat(rideRepository.existsByBikeId(withRides.getId())).isTrue();
        assertThat(rideRepository.existsByBikeId(withoutRides.getId())).isFalse();
    }

    @Test
    void distanceKeepsTwoDecimalPlaces() {
        Bike bike = persistBike("Synthetic Road Bike");
        Ride saved = entityManager.persistFlushFind(
                new Ride(LocalDate.of(2026, 12, 1), new BigDecimal("42.75"), 90, 300, null, bike));

        assertThat(saved.getDistanceKm()).isEqualByComparingTo("42.75");
    }

    @Test
    void findByDateBetweenIncludesBothEndDaysWithBikesLoaded() {
        Bike bike = persistBike("Synthetic Road Bike");
        LocalDate monday = LocalDate.of(2026, 12, 14);
        persistRide(monday.minusDays(1), "day before", bike);
        persistRide(monday, "first day", bike);
        persistRide(monday.plusDays(3), "midweek", bike);
        persistRide(monday.plusDays(6), "last day", bike);
        persistRide(monday.plusDays(7), "day after", bike);
        entityManager.flush();
        entityManager.clear();

        List<Ride> rides = rideRepository.findByDateBetween(monday, monday.plusDays(6));

        assertThat(rides).extracting(Ride::getNotes)
                .containsExactlyInAnyOrder("first day", "midweek", "last day");
        assertThat(entityManager.getEntityManager().getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(rides.getFirst(), "bike")).isTrue();
    }

    @Test
    void findByDateBetweenReturnsAnEmptyListForAWeekWithNoRides() {
        Bike bike = persistBike("Synthetic Road Bike");
        persistRide(LocalDate.of(2026, 12, 1), null, bike);

        assertThat(rideRepository.findByDateBetween(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20)))
                .isEmpty();
    }
}
