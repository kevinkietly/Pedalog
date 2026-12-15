package com.pedalog.api.bike;

/** What the API returns for a bike. Entities never leave the API. */
public record BikeResponse(Long id, String name, BikeType type, String notes) {

    static BikeResponse from(Bike bike) {
        return new BikeResponse(bike.getId(), bike.getName(), bike.getType(), bike.getNotes());
    }
}
