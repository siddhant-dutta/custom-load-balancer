package com.loadbalancer.java;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class HealthChecker {
    private final List<BackendServer> servers;
    private final HttpClient httpClient;

    public HealthChecker(List<BackendServer> servers) {
        this.servers = servers;
        // Dedicated client for pinging, with a strict 2-second timeout
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    // Starts the background loop
    public void start() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        // Run the checkHealth method immediately, then every 10 seconds
        scheduler.scheduleAtFixedRate(this::checkHealth, 0, 10, TimeUnit.SECONDS);
        System.out.println("🩺 Active Health Checker started. Pinging every 10 seconds...");
    }

    private void checkHealth() {
        for (BackendServer server : servers) {
            try {
                // Ping the root URL. In a real app, this might be "/health"
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(server.getUrl()))
                        .GET()
                        .timeout(Duration.ofSeconds(2)) // Read timeout
                        .build();

                // We only care about the status code, so we discard the body
                HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());

                if (response.statusCode() == 200) {
                    if (!server.isAlive()) {
                        System.out.println("💚 Server " + server.getUrl() + " is back ONLINE.");
                        server.setAlive(true);
                    }
                } else {
                    markAsDead(server, "HTTP " + response.statusCode());
                }

            } catch (Exception e) {
                // Catching exceptions like ConnectException or TimeoutException
                markAsDead(server, e.getMessage());
            }
        }
    }

    private void markAsDead(BackendServer server, String reason) {
        if (server.isAlive()) {
            System.out.println("💔 Server " + server.getUrl() + " is OFFLINE. Reason: " + reason);
            server.setAlive(false);
        }
    }
}