package com.pedalog.api.bike;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class BikeRepositoryTest {

    @Autowired
    private BikeRepository bikeRepository;

    @Test
    void findAllIsSortedByName() {
        bikeRepository.save(new Bike("Synthetic Road Bike", BikeType.ROAD, null));
        bikeRepository.save(new Bike("Synthetic Commuter", BikeType.COMMUTER, null));
        bikeRepository.save(new Bike("Synthetic Gravel Bike", BikeType.GRAVEL, null));

        assertThat(bikeRepository.findAllByOrderByNameAsc())
                .extracting(Bike::getName)
                .containsExactly("Synthetic Commuter", "Synthetic Gravel Bike", "Synthetic Road Bike");
    }

    @Test
    void typeIsStoredAsText() {
        Bike saved = bikeRepository.saveAndFlush(new Bike("Synthetic MTB", BikeType.MOUNTAIN, "notes"));

        assertThat(bikeRepository.findById(saved.getId()))
                .get()
                .extracting(Bike::getType)
                .isEqualTo(BikeType.MOUNTAIN);
    }
}
