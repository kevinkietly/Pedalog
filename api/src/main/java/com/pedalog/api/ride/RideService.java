package com.pedalog.api.ride;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pedalog.api.bike.Bike;
import com.pedalog.api.bike.BikeRepository;
import com.pedalog.api.error.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class RideService {

    private final RideRepository rideRepository;
    private final BikeRepository bikeRepository;

    public RideService(RideRepository rideRepository, BikeRepository bikeRepository) {
        this.rideRepository = rideRepository;
        this.bikeRepository = bikeRepository;
    }

    public List<RideResponse> findAll() {
        return rideRepository.findAllByOrderByDateDescIdDesc().stream().map(RideResponse::from).toList();
    }

    public RideResponse findById(Long id) {
        return RideResponse.from(getRide(id));
    }

    @Transactional
    public RideResponse create(RideRequest request) {
        Ride ride = new Ride(
                request.date(),
                request.distanceKm(),
                request.movingTimeMinutes(),
                request.elevationGainM(),
                request.notes(),
                getBike(request.bikeId()));
        return RideResponse.from(rideRepository.save(ride));
    }

    @Transactional
    public RideResponse update(Long id, RideRequest request) {
        Ride ride = getRide(id);
        ride.setDate(request.date());
        ride.setDistanceKm(request.distanceKm());
        ride.setMovingTimeMinutes(request.movingTimeMinutes());
        ride.setElevationGainM(request.elevationGainM());
        ride.setNotes(request.notes());
        ride.setBike(getBike(request.bikeId()));
        return RideResponse.from(ride);
    }

    @Transactional
    public void delete(Long id) {
        rideRepository.delete(getRide(id));
    }

    private Ride getRide(Long id) {
        return rideRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ride", id));
    }

    private Bike getBike(Long id) {
        return bikeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bike", id));
    }
}
