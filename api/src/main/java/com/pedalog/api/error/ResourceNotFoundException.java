package com.pedalog.api.error;

/** Thrown when a bike or ride id does not exist. Mapped to 404 by {@link ApiExceptionHandler}. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Long id) {
        super(resource + " " + id + " was not found");
    }
}
