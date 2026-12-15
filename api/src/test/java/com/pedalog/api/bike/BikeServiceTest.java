package com.pedalog.api.bike;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.pedalog.api.error.BikeInUseException;
import com.pedalog.api.error.ResourceNotFoundException;
import com.pedalog.api.ride.RideRepository;

@ExtendWith(MockitoExtension.class)
class BikeServiceTest {

    @Mock
    private BikeRepository bikeRepository;

    @Mock
    private RideRepository rideRepository;

    @InjectMocks
    private BikeService bikeService;

    @Test
    void findAllMapsEntitiesToResponses() {
        when(bikeRepository.findAllByOrderByNameAsc())
                .thenReturn(List.of(new Bike("Synthetic Road Bike", BikeType.ROAD, null)));

        List<BikeResponse> bikes = bikeService.findAll();

        assertThat(bikes).extracting(BikeResponse::name).containsExactly("Synthetic Road Bike");
    }

    @Test
    void createTrimsTheNameAndSaves() {
        when(bikeRepository.save(any(Bike.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BikeResponse created = bikeService.create(new BikeRequest("  Synthetic Gravel Bike ", BikeType.GRAVEL, "notes"));

        assertThat(created.name()).isEqualTo("Synthetic Gravel Bike");
        assertThat(created.type()).isEqualTo(BikeType.GRAVEL);
        assertThat(created.notes()).isEqualTo("notes");
    }

    @Test
    void findByIdThrowsWhenTheBikeDoesNotExist() {
        when(bikeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bikeService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Bike 99 was not found");
    }

    @Test
    void updateChangesEveryField() {
        Bike bike = new Bike("Old name", BikeType.ROAD, null);
        when(bikeRepository.findById(1L)).thenReturn(Optional.of(bike));

        BikeResponse updated = bikeService.update(1L, new BikeRequest("New name", BikeType.COMMUTER, "Fenders"));

        assertThat(updated.name()).isEqualTo("New name");
        assertThat(bike.getType()).isEqualTo(BikeType.COMMUTER);
        assertThat(bike.getNotes()).isEqualTo("Fenders");
    }

    @Test
    void deleteRemovesABikeWithNoRides() {
        Bike bike = new Bike("Synthetic Road Bike", BikeType.ROAD, null);
        when(bikeRepository.findById(1L)).thenReturn(Optional.of(bike));
        when(rideRepository.existsByBikeId(1L)).thenReturn(false);

        bikeService.delete(1L);

        verify(bikeRepository).delete(bike);
    }

    @Test
    void deleteIsBlockedWhileTheBikeHasRides() {
        Bike bike = new Bike("Synthetic Road Bike", BikeType.ROAD, null);
        when(bikeRepository.findById(1L)).thenReturn(Optional.of(bike));
        when(rideRepository.existsByBikeId(1L)).thenReturn(true);

        assertThatThrownBy(() -> bikeService.delete(1L)).isInstanceOf(BikeInUseException.class);
        verify(bikeRepository, never()).delete(any());
    }

    @Test
    void deleteThrowsWhenTheBikeDoesNotExist() {
        when(bikeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bikeService.delete(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
