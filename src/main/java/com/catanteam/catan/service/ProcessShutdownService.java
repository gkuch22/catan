package com.catanteam.catan.service;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ProcessShutdownService implements GameShutdownService {
    private final ConfigurableApplicationContext applicationContext;
    private final boolean enabled;
    private final ScheduledExecutorService executor;
    private final Object lock = new Object();
    private ScheduledFuture<?> scheduledShutdown;

    public ProcessShutdownService(
        ConfigurableApplicationContext applicationContext,
        @Value("${catan.shutdown.enabled:true}") boolean enabled
    ) {
        this.applicationContext = applicationContext;
        this.enabled = enabled;
        this.executor = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "catan-process-shutdown");
                thread.setDaemon(false);
                return thread;
            }
        });
    }

    @Override
    public void scheduleShutdown(Duration delay, String reason) {
        if (!enabled) {
            log.info("process shutdown requested but disabled: reason={}", reason);
            return;
        }

        long delayMs = Math.max(0L, delay.toMillis());
        synchronized (lock) {
            if (scheduledShutdown != null && !scheduledShutdown.isDone()) {
                if (delayMs > 0L) {
                    log.info("process shutdown already scheduled: reason={}", reason);
                    return;
                }

                scheduledShutdown.cancel(false);
                log.info("immediate process shutdown requested; replacing scheduled shutdown");
            }

            scheduledShutdown = executor.schedule(() -> shutdownProcess(reason), delayMs, TimeUnit.MILLISECONDS);
            log.info("process shutdown scheduled in {} ms: reason={}", delayMs, reason);
        }
    }

    @Override
    public void cancelScheduledShutdown() {
        synchronized (lock) {
            if (scheduledShutdown != null && !scheduledShutdown.isDone()) {
                scheduledShutdown.cancel(false);
                log.info("process shutdown canceled");
            }
            scheduledShutdown = null;
        }
    }

    private void shutdownProcess(String reason) {
        log.info("shutting down process: reason={}", reason);
        int exitCode = SpringApplication.exit(applicationContext, () -> 0);
        System.exit(exitCode);
    }
}
