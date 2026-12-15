package com.pedalog.api.ride;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideRepository extends JpaRepository<Ride, Long> {

    /** Newest first; loads each ride's bike in the same query to avoid N+1 selects. */
    @EntityGraph(attributePaths = "bike")
    List<Ride> findAllByOrderByDateDescIdDesc();

    boolean existsByBikeId(Long bikeId);

    /**
     * Rides from {@code from} to {@code to}, both days included, with each ride's bike loaded.
     * Used by the weekly stats (spec 5.2).
     */
    @EntityGraph(attributePaths = "bike")
    List<Ride> findByDateBetween(LocalDate from, LocalDate to);
}
