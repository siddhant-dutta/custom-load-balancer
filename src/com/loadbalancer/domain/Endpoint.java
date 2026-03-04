package com.loadbalancer.domain;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable endpoint descriptor.
 * As a record, it automatically gets equals(), hashCode(), and toString().
 */
public record Endpoint(
        String id,
        URI uri,
        int weight,
        Map<String, String> metadata,
        boolean isHealthy
) {
    // A "Compact Constructor" allows validation without rewriting field assignments
    public Endpoint {
        Objects.requireNonNull(id, "Endpoint ID cannot be null");
        Objects.requireNonNull(uri, "Endpoint URI cannot be null");
        weight = Math.max(1, weight);
        metadata = Map.copyOf(metadata); // Ensures deep immutability
    }

    // Functional update method for the Health Checker
    public Endpoint withHealthy(boolean newHealthy) {
        if (this.isHealthy == newHealthy) {
            return this; // Small optimization to avoid allocating memory if state hasn't changed
        }
        return new Endpoint(id, uri, weight, metadata, newHealthy);
    }
}