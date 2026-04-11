package com.loadbalancer;

import com.loadbalancer.domain.Endpoint;

import java.net.URI;
import java.util.List;
import java.util.Map;

public final class Main {

    public static void main(String[] args) {
        try {
            int loadBalancerPort = 8080;
            List<Endpoint> endpoints = createDefaultEndpoints();

            LoadBalancerApp app = new LoadBalancerApp(loadBalancerPort, endpoints);
            app.start();

            // Add a shutdown hook so if you press Ctrl+C, it cleans up threads properly
            Runtime.getRuntime().addShutdownHook(new Thread(app::stop));

            // Keep the main thread alive indefinitely since the server runs on background threads
            Thread.currentThread().join();

        } catch (Exception e) {
            System.err.println("CRITICAL: Failed to start the Load Balancer.");
            e.printStackTrace();
        }
    }

    private static List<Endpoint> createDefaultEndpoints() {
        return List.of(
                new Endpoint("srv1", URI.create("http://localhost:8081"), 1, Map.of(), false),
                new Endpoint("srv2", URI.create("http://localhost:8082"), 1, Map.of(), false),
                new Endpoint("srv3", URI.create("http://localhost:8083"), 1, Map.of(), false),
                new Endpoint("srv4", URI.create("http://localhost:8084"), 1, Map.of(), false)
        );
    }
}