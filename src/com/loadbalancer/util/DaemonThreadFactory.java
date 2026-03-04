package com.loadbalancer.util;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class DaemonThreadFactory implements ThreadFactory {
    private final String namePrefix;
    private final AtomicInteger threadNumber = new AtomicInteger(1);

    public DaemonThreadFactory(String namePrefix) {
        this.namePrefix = namePrefix;
    }

    @Override
    public Thread newThread(Runnable r) {
        // 1. Create the thread and give it a readable name (e.g., "health-checker-1")
        Thread t = new Thread(r, namePrefix + "-" + threadNumber.getAndIncrement());

        // 2. Set it as a background daemon thread
        t.setDaemon(true);

        // 3. Ensure normal priority so it doesn't hog the CPU
        if (t.getPriority() != Thread.NORM_PRIORITY) {
            t.setPriority(Thread.NORM_PRIORITY);
        }

        return t;
    }
}