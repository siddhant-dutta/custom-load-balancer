package com.loadbalancer.healthcheck;

import com.loadbalancer.domain.Endpoint;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class HealthChecker {
    private final ScheduledExecutorService scheduledExec;
    private final ExecutorService probeExecutor;
    private final Duration interval;
    private final Predicate<Endpoint> probe;
    private final Consumer<List<Endpoint>> changeListener;

    private final AtomicReference<List<Endpoint>> endpointsRef = new AtomicReference<>(List.of());
    private ScheduledFuture<?> future;

    public HealthChecker(ScheduledExecutorService scheduledExec,
                         Duration interval,
                         Predicate<Endpoint> probe,
                         Consumer<List<Endpoint>> changeListener) {
        this.scheduledExec = Objects.requireNonNull(scheduledExec);
        this.probeExecutor = Executors.newVirtualThreadPerTaskExecutor();
        this.interval = Objects.requireNonNull(interval);
        this.probe = Objects.requireNonNull(probe);
        this.changeListener = Objects.requireNonNull(changeListener);
    }

    public void start(List<Endpoint> initial) {
        endpointsRef.set(List.copyOf(initial));
        future = scheduledExec.scheduleAtFixedRate(
                this::runChecks, 0, Math.max(1, interval.toMillis()), TimeUnit.MILLISECONDS
        );
    }

    public void updateEndpoints(List<Endpoint> newEndpoints) {
        endpointsRef.set(List.copyOf(newEndpoints));
    }

    public void shutdown() {
        if (future != null) future.cancel(true);
        scheduledExec.shutdownNow();
        probeExecutor.shutdownNow();
    }

    // --- Core Pipeline ---

    private void runChecks() {
        List<Endpoint> currentEndpoints = endpointsRef.get();
        if (currentEndpoints.isEmpty()) return;

        List<Callable<Endpoint>> tasks = buildProbeTasks(currentEndpoints);

        try {
            List<Future<Endpoint>> futures = probeExecutor.invokeAll(tasks);
            processResults(currentEndpoints, futures);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Health check execution was interrupted.");
        }
    }

    // --- Extracted Helpers ---

    private List<Callable<Endpoint>> buildProbeTasks(List<Endpoint> endpoints) {
        return endpoints.stream()
                .map(this::createSingleProbeTask)
                .toList();
    }

    private Callable<Endpoint> createSingleProbeTask(Endpoint endpoint) {
        return () -> {
            boolean isHealthy;
            try {
                isHealthy = probe.test(endpoint);
            } catch (Exception ex) {
                isHealthy = false;
            }
            return endpoint.withHealthy(isHealthy);
        };
    }

    private void processResults(List<Endpoint> currentEndpoints, List<Future<Endpoint>> futures) {
        List<Endpoint> updatedEndpoints = new ArrayList<>(currentEndpoints.size());
        boolean topologyChanged = false;

        for (int i = 0; i < futures.size(); i++) {
            Endpoint oldState = currentEndpoints.get(i);
            Endpoint newState = resolveFuture(futures.get(i), oldState);

            updatedEndpoints.add(newState);

            if (oldState.isHealthy() != newState.isHealthy()) {
                topologyChanged = true;
            }
        }

        if (topologyChanged) {
            applyAndNotify(updatedEndpoints);
        }
    }

    private Endpoint resolveFuture(Future<Endpoint> future, Endpoint fallbackState) {
        try {
            return future.get(); // Returns instantly since invokeAll waits for completion
        } catch (InterruptedException | ExecutionException e) {
            // Failsafe: If the virtual thread itself crashes, mark the endpoint as unhealthy
            return fallbackState.withHealthy(false);
        }
    }

    private void applyAndNotify(List<Endpoint> updatedEndpoints) {
        List<Endpoint> immutableUpdate = List.copyOf(updatedEndpoints);
        endpointsRef.set(immutableUpdate);

        try {
            changeListener.accept(immutableUpdate);
        } catch (Exception e) {
            System.err.println("Error notifying health change listeners: " + e.getMessage());
        }
    }
}