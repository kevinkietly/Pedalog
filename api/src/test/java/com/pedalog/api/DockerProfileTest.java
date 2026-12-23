package com.pedalog.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import com.pedalog.api.bike.BikeRepository;

/**
 * Checks the settings of the {@code docker} profile. An in-memory H2 database
 * stands in for PostgreSQL ({@code @AutoConfigureTestDatabase}), so no database has to be running.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "DB_HOST=db.example",
        "DB_PASSWORD=synthetic-password"
})
@ActiveProfiles("docker")
@AutoConfigureTestDatabase
class DockerProfileTest {

    @Autowired
    private Environment environment;

    @Autowired
    private BikeRepository bikeRepository;

    @Test
    void connectsToPostgresUsingEnvironmentVariables() {
        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://db.example:5432/pedalog");
        assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("pedalog");
        assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("synthetic-password");
    }

    @Test
    void keepsExistingDataOnRestart() {
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("update");
    }

    @Test
    void startsWithoutDemoData() {
        assertThat(bikeRepository.count()).isZero();
    }
}
