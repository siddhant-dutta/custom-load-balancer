package com.loadbalancer.healthcheck;

import com.loadbalancer.domain.Endpoint;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.util.function.Predicate;

public class TcpHealthProbe implements Predicate<Endpoint> {
    private final int timeoutMs;

    public TcpHealthProbe(int timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    @Override
    public boolean test(Endpoint endpoint) {
        URI u = endpoint.uri();
        String host = u.getHost();
        int port = (u.getPort() == -1) ? (u.getScheme().equals("https") ? 443 : 80) : u.getPort();

        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}