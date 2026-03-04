package com.loadbalancer.network;

import com.loadbalancer.LoadBalancer;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class ProxyServer {
    private final HttpServer server;

    public ProxyServer(int port, LoadBalancer loadBalancer) throws IOException {
        // 1. Bind to the port
        this.server = HttpServer.create(new InetSocketAddress(port), 0);

        // 2. Map the routes to the handler
        this.server.createContext("/", new ProxyHandler(loadBalancer));

        // 3. Power it with Virtual Threads
        this.server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    }

    public void start() {
        server.start();
        System.out.println("🚀 HTTP Proxy Server listening on port " + server.getAddress().getPort());
    }

    public void stop() {
        // The '0' indicates it should shut down immediately without waiting for active requests
        server.stop(0);
        System.out.println("🛑 HTTP Proxy Server stopped.");
    }
}