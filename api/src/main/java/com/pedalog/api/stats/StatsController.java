package com.pedalog.api.stats;

// TODO(Kevin): milestone 3. You write this class. StatsControllerTest says what it must do.
//
//  1. Make it a REST controller for GET /api/stats/weekly?weekStart=YYYY-MM-DD
//     (compare RideController).
//  2. Take StatsService through constructor injection.
//  3. Read weekStart as a LocalDate request parameter and hand it to the service. Keep the
//     controller thin: no arithmetic here.
//  4. A missing or malformed weekStart must give 400 as a problem detail. Check what
//     ApiExceptionHandler (and the Spring class it extends) already does before adding code.
//
// Run just these tests with:  ./mvnw test -Dtest=StatsControllerTest
public class StatsController {
}
