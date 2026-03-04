package com.loadbalancer.network;

import com.loadbalancer.LoadBalancer;
import com.loadbalancer.domain.Endpoint;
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
import java.util.Optional;

public class ProxyHandler implements HttpHandler {
    private final LoadBalancer loadBalancer;
    private final HttpClient httpClient;

    public ProxyHandler(LoadBalancer loadBalancer) {
        this.loadBalancer = loadBalancer;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    // --- Core Routing Pipeline ---

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            // 1. Ask the engine for the next available server
            Optional<Endpoint> targetOpt = loadBalancer.select();

            // 2. Handle catastrophic failure (no servers alive)
            if (targetOpt.isEmpty()) {
                respondWithError(exchange, 503, "503 Service Unavailable: No healthy backend servers.");
                return;
            }

            // 3. Forward the traffic
            forwardTraffic(exchange, targetOpt.get());

        } finally {
            // Guarantee the connection is closed to prevent memory/file-descriptor leaks
            exchange.close();
        }
    }

    private void forwardTraffic(HttpExchange exchange, Endpoint target) throws IOException {
        URI targetUri = buildTargetUri(exchange.getRequestURI(), target);

        try {
            HttpRequest backendRequest = buildBackendRequest(exchange, targetUri);

            // Send request to backend
            HttpResponse<byte[]> backendResponse = httpClient.send(
                    backendRequest, HttpResponse.BodyHandlers.ofByteArray()
            );

            // Pipe backend response to the client
            sendResponseToClient(exchange, backendResponse);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            respondWithError(exchange, 500, "500 Internal Server Error: Request interrupted.");
        } catch (Exception e) {
            System.err.println("Failed to forward request to " + target.uri() + " : " + e.getMessage());
            respondWithError(exchange, 502, "502 Bad Gateway: Upstream server failed.");
        }
    }

    // --- Extracted HTTP Helpers ---

    private URI buildTargetUri(URI clientUri, Endpoint target) {
        String path = clientUri.getPath() != null ? clientUri.getPath() : "";
        String query = clientUri.getQuery() != null ? "?" + clientUri.getQuery() : "";
        return URI.create(target.uri().toString() + path + query);
    }

    private HttpRequest buildBackendRequest(HttpExchange exchange, URI targetUri) {
        InputStream requestBody = exchange.getRequestBody();

        // Note: In a full enterprise network, you would also copy HTTP headers here
        return HttpRequest.newBuilder()
                .uri(targetUri)
                .method(exchange.getRequestMethod(), HttpRequest.BodyPublishers.ofInputStream(() -> requestBody))
                .build();
    }

    private void sendResponseToClient(HttpExchange exchange, HttpResponse<byte[]> backendResponse) throws IOException {
        byte[] responseBody = backendResponse.body();
        exchange.sendResponseHeaders(backendResponse.statusCode(), responseBody.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBody);
        }
    }

    private void respondWithError(HttpExchange exchange, int statusCode, String message) throws IOException {
        byte[] responseBytes = message.getBytes();
        exchange.sendResponseHeaders(statusCode, responseBytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }
}