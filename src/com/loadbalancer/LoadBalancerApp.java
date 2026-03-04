package com.loadbalancer;

import com.loadbalancer.domain.Endpoint;
import com.loadbalancer.healthcheck.HealthChecker;
import com.loadbalancer.healthcheck.TcpHealthProbe;
import com.loadbalancer.network.ProxyServer;
import com.loadbalancer.strategy.RoundRobinStrategy;
import com.loadbalancer.util.DaemonThreadFactory;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class LoadBalancerApp {
    private final DefaultLoadBalancer loadBalancer;
    private final HealthChecker healthChecker;
    private final ScheduledExecutorService checkerExec;
    private final ProxyServer proxyServer; // NEW: The actual listener

    public LoadBalancerApp(int port, List<Endpoint> endpoints) throws IOException {
        // 1. Initialize Domain Logic
        this.loadBalancer = new DefaultLoadBalancer(new RoundRobinStrategy());
        this.loadBalancer.updateEndpoints(endpoints);

        // 2. Initialize Background Health Checking
        this.checkerExec = Executors.newSingleThreadScheduledExecutor(new DaemonThreadFactory("health-checker"));
        this.healthChecker = new HealthChecker(
                checkerExec,
                Duration.ofSeconds(5),
                new TcpHealthProbe(200),
                loadBalancer::updateEndpoints
        );

        this.proxyServer = new ProxyServer(port, loadBalancer);
    }

    public void start() {
        healthChecker.start(loadBalancer.getEndpoints()); // Start pinging backends
        proxyServer.start();                               // Start accepting client traffic
        System.out.println("🚀 Layer 7 Load Balancer started "+ "with " + loadBalancer.getEndpoints().size() + " endpoints.");
    }

    public void stop() {
        proxyServer.stop(); // Stop accepting new traffic immediately
        healthChecker.shutdown();
        loadBalancer.shutdown();
        checkerExec.shutdownNow();
        System.out.println("System shut down gracefully.");
    }
}