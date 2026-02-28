package com.loadbalancer.java;
import java.util.List;

public interface RoutingStrategy {
    BackendServer getNextServer(List<BackendServer> healthyServers);
}