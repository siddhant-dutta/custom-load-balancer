// java
package com.loadbalancer.strategy;

import com.loadbalancer.domain.Endpoint;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public final class RoundRobinStrategy implements LoadBalancingStrategy {
    private final AtomicInteger idx = new AtomicInteger(0);

    @Override
    public Optional<Endpoint> select(List<Endpoint> endpoints) {
        int n = endpoints.size();
        if (n == 0) return Optional.empty();
        int i = Math.floorMod(idx.getAndIncrement(), n);
        // iterate until a healthy endpoint is found or all tried
        for (int k = 0; k < n; k++) {
            Endpoint e = endpoints.get((i + k) % n);
            if (e.isHealthy()) return Optional.of(e);
        }
        return Optional.empty();
    }

    @Override
    public void onUpdate(List<Endpoint> endpoints) {

        LoadBalancingStrategy.super.onUpdate(endpoints);
    }
}