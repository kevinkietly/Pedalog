package com.pedalog.api.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.pedalog.api.bike.Bike;
import com.pedalog.api.bike.BikeRepository;
import com.pedalog.api.bike.BikeType;
import com.pedalog.api.error.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class RideServiceTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 14);

    @Mock
    private RideRepository rideRepository;

    @Mock
    private BikeRepository bikeRepository;

    @InjectMocks
    private RideService rideService;

    private final Bike roadBike = new Bike("Synthetic Road Bike", BikeType.ROAD, null);
    private final Bike gravelBike = new Bike("Synthetic Gravel Bike", BikeType.GRAVEL, null);

    private RideRequest request(Long bikeId) {
        return new RideRequest(DATE, new BigDecimal("42.50"), 95, 480, "Synthetic ride", bikeId);
    }

    @Test
    void findAllMapsRidesIncludingTheBikeName() {
        when(rideRepository.findAllByOrderByDateDescIdDesc())
                .thenReturn(List.of(new Ride(DATE, new BigDecimal("10.00"), 30, 50, null, roadBike)));

        List<RideResponse> rides = rideService.findAll();

        assertThat(rides).singleElement().satisfies(ride -> {
            assertThat(ride.distanceKm()).isEqualByComparingTo("10");
            assertThat(ride.bikeName()).isEqualTo("Synthetic Road Bike");
        });
    }

    @Test
    void createAttachesTheBikeAndSaves() {
        when(bikeRepository.findById(1L)).thenReturn(Optional.of(roadBike));
        when(rideRepository.save(any(Ride.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RideResponse created = rideService.create(request(1L));

        assertThat(created.date()).isEqualTo(DATE);
        assertThat(created.distanceKm()).isEqualByComparingTo("42.50");
        assertThat(created.movingTimeMinutes()).isEqualTo(95);
        assertThat(created.elevationGainM()).isEqualTo(480);
        assertThat(created.bikeName()).isEqualTo("Synthetic Road Bike");
    }

    @Test
    void createWithUnknownBikeThrowsAndSavesNothing() {
        when(bikeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rideService.create(request(99L)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Bike 99 was not found");
        verify(rideRepository, never()).save(any());
    }

    @Test
    void updateChangesEveryFieldIncludingTheBike() {
        Ride ride = new Ride(DATE.minusDays(1), new BigDecimal("5.00"), 20, 10, "old", roadBike);
        when(rideRepository.findById(7L)).thenReturn(Optional.of(ride));
        when(bikeRepository.findById(2L)).thenReturn(Optional.of(gravelBike));

        RideResponse updated = rideService.update(7L, request(2L));

        assertThat(updated.date()).isEqualTo(DATE);
        assertThat(updated.notes()).isEqualTo("Synthetic ride");
        assertThat(ride.getBike()).isSameAs(gravelBike);
    }

    @Test
    void findByIdThrowsWhenTheRideDoesNotExist() {
        when(rideRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rideService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Ride 99 was not found");
    }

    @Test
    void deleteRemovesTheRide() {
        Ride ride = new Ride(DATE, new BigDecimal("5.00"), 20, 10, null, roadBike);
        when(rideRepository.findById(7L)).thenReturn(Optional.of(ride));

        rideService.delete(7L);

        verify(rideRepository).delete(ride);
    }
}
