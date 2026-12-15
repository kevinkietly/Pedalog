package com.pedalog.api.bike;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pedalog.api.error.BikeInUseException;
import com.pedalog.api.error.ResourceNotFoundException;
import com.pedalog.api.ride.RideRepository;

@Service
@Transactional(readOnly = true)
public class BikeService {

    private final BikeRepository bikeRepository;
    private final RideRepository rideRepository;

    public BikeService(BikeRepository bikeRepository, RideRepository rideRepository) {
        this.bikeRepository = bikeRepository;
        this.rideRepository = rideRepository;
    }

    public List<BikeResponse> findAll() {
        return bikeRepository.findAllByOrderByNameAsc().stream().map(BikeResponse::from).toList();
    }

    public BikeResponse findById(Long id) {
        return BikeResponse.from(getBike(id));
    }

    @Transactional
    public BikeResponse create(BikeRequest request) {
        Bike bike = new Bike(request.name().strip(), request.type(), request.notes());
        return BikeResponse.from(bikeRepository.save(bike));
    }

    @Transactional
    public BikeResponse update(Long id, BikeRequest request) {
        Bike bike = getBike(id);
        bike.setName(request.name().strip());
        bike.setType(request.type());
        bike.setNotes(request.notes());
        return BikeResponse.from(bike);
    }

    /** Deleting a bike that still has rides is blocked with 409 (spec 9.3). */
    @Transactional
    public void delete(Long id) {
        Bike bike = getBike(id);
        if (rideRepository.existsByBikeId(id)) {
            throw new BikeInUseException(id);
        }
        bikeRepository.delete(bike);
    }

    private Bike getBike(Long id) {
        return bikeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bike", id));
    }
}
