package com.catanteam.catan.service;

import java.time.Duration;

public interface GameShutdownService {
    void scheduleShutdown(Duration delay, String reason);

    default void shutdownNow(String reason) {
        scheduleShutdown(Duration.ZERO, reason);
    }

    void cancelScheduledShutdown();

    static GameShutdownService noop() {
        return new GameShutdownService() {
            @Override
            public void scheduleShutdown(Duration delay, String reason) {
            }

            @Override
            public void cancelScheduledShutdown() {
            }
        };
    }
}
