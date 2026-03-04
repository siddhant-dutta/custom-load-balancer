package com.loadbalancer.strategy;

import com.loadbalancer.domain.Endpoint;

import java.util.List;
import java.util.Optional;

public interface LoadBalancingStrategy {
    // Choose an index from 0..n-1 given current endpoints snapshot
    Optional<Endpoint> select(List<Endpoint> endpoints);
    // Optional lifecycle hooks
    default void onUpdate(List<Endpoint> endpoints) {}
    default void shutdown() {}
}