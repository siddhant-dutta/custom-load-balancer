// java
package com.loadbalancer;

import com.loadbalancer.domain.Endpoint;

import java.util.Optional;

public interface LoadBalancer {
    // Select a healthy endpoint for a request (may return empty if none)
    Optional<Endpoint> select();
    // Update endpoints atomically (from discovery/config)
    void updateEndpoints(java.util.List<Endpoint> endpoints);
    // Trigger graceful shutdown/drain
    void shutdown();
}