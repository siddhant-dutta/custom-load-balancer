package com.loadbalancer.java;

public class BackendServer {
    private final String url;
    private volatile boolean isAlive = true; // Volatile ensures thread visibility

    public BackendServer(String url) {
        this.url = url;
    }

    public String getUrl() { return url; }
    public boolean isAlive() { return isAlive; }
    public void setAlive(boolean alive) { isAlive = alive; }
}