package com.loadbalancer.java;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RoundRobinStrategy implements RoutingStrategy {
    private final AtomicInteger counter = new AtomicInteger(0);

    @Override
    public BackendServer getNextServer(List<BackendServer> healthyServers) {
        if (healthyServers.isEmpty()) return null;
        int index = counter.getAndIncrement() % healthyServers.size();
        return healthyServers.get(Math.abs(index));
    }
}