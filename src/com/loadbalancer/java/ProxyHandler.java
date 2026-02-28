package com.loadbalancer.java;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ProxyHandler implements HttpHandler {

    private final LoadBalancer loadBalancer;
    private final HttpClient httpClient;

    // Inject the LoadBalancer so this handler knows where to get the next server
    public ProxyHandler(LoadBalancer loadBalancer) {
        this.loadBalancer = loadBalancer;

        // Create a single, reusable HttpClient for performance
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        // 1. Get the next available backend server
        BackendServer targetServer = loadBalancer.getNextAvailableServer();

        // 2. Handle the case where all servers are down
        if (targetServer == null) {
            String errorMsg = "503 Service Unavailable: No healthy backend servers.";
            exchange.sendResponseHeaders(503, errorMsg.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(errorMsg.getBytes());
            }
            return;
        }

        // 3. Construct the target URL (e.g., "http://localhost:8081/api/users")
        String targetUrl = targetServer.getUrl() + exchange.getRequestURI().toString();
        System.out.println("Routing " + exchange.getRequestMethod() + " request to -> " + targetUrl);

        try {
            // 4. Build the outgoing request to the backend server
            InputStream requestBody = exchange.getRequestBody();
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .method(exchange.getRequestMethod(), HttpRequest.BodyPublishers.ofInputStream(() -> requestBody));

            // (Optional but good practice: copy headers from original request to the new request here)

            // 5. Send the request to the backend and wait for the response
            HttpRequest backendRequest = requestBuilder.build();
            HttpResponse<byte[]> backendResponse = httpClient.send(backendRequest, HttpResponse.BodyHandlers.ofByteArray());

            // 6. Send the backend's HTTP status code back to the client
            byte[] responseBody = backendResponse.body();
            exchange.sendResponseHeaders(backendResponse.statusCode(), responseBody.length);

            // 7. Write the backend's response body back to the client
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBody);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            exchange.sendResponseHeaders(500, 0);
        } catch (Exception e) {
            System.err.println("Failed to forward request to " + targetServer.getUrl());
            exchange.sendResponseHeaders(502, 0); // 502 Bad Gateway
        } finally {
            exchange.close();
        }
    }
}