package com.pedalog.api.bike;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST and PUT /api/bikes. */
public record BikeRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull BikeType type,
        @Size(max = 1000) String notes) {
}
