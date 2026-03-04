package com.loadbalancer;

import com.loadbalancer.domain.Endpoint;
import com.loadbalancer.strategy.LoadBalancingStrategy;

import java.util.List;
import java.util.Optional;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public final class DefaultLoadBalancer implements LoadBalancer {
    private final LoadBalancingStrategy strategy;
    private final AtomicReference<List<Endpoint>> snapshot = new AtomicReference<>(List.of());

    public DefaultLoadBalancer(LoadBalancingStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy);
    }

    @Override
    public Optional<Endpoint> select() {
        // Lock-free read on the hot path
        return strategy.select(snapshot.get());
    }

    @Override
    public void updateEndpoints(List<Endpoint> endpoints) {
        // Prevent race conditions by using a local variable
        List<Endpoint> newSnapshot = List.copyOf(endpoints);
        snapshot.set(newSnapshot);

        // Notify strategy of topology change (useful for Consistent Hashing or Weighted strategies)
        strategy.onUpdate(newSnapshot);
    }

    @Override
    public void shutdown() {
        strategy.shutdown();
    }

    // Optional but helpful getter if other components (like your Facade) need to view the current state
    public List<Endpoint> getEndpoints() {
        return snapshot.get();
    }
}