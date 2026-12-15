package com.pedalog.api.error;

/** Thrown when deleting a bike that still has rides. Mapped to 409 by {@link ApiExceptionHandler}. */
public class BikeInUseException extends RuntimeException {

    public BikeInUseException(Long bikeId) {
        super("Bike " + bikeId + " still has rides. Delete or move its rides first.");
    }
}
