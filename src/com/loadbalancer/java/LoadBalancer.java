package com.loadbalancer.java;
import java.util.List;

public class LoadBalancer {
    private final List<BackendServer> servers;
    private final RoutingStrategy strategy;

    public LoadBalancer(List<BackendServer> servers, RoutingStrategy strategy) {
        this.servers = servers;
        this.strategy = strategy;
    }

    public BackendServer getNextAvailableServer() {
        List<BackendServer> healthyServers = servers.stream()
                .filter(BackendServer::isAlive)
                .toList();
        return strategy.getNextServer(healthyServers);
    }

    public List<BackendServer> getAllServers() {
        return servers;
    }
}