package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.TurnModels.TurnEventType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.AllArgsConstructor;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimerPayload;

@Data
@EqualsAndHashCode(callSuper = true)
public class StartTimer extends TurnEvent<StartTimerPayload> {
    private int duration;
    private long startTime;

    // shared scheduler for all timers
    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(1);

    // handle to scheduled task so endEvent can cancel it
    private transient ScheduledFuture<?> scheduledFuture;

    // mark whether end has already been invoked to avoid duplicate onEnd runs
    private final AtomicBoolean ended = new AtomicBoolean(false);

    public StartTimer(int duration, Consumer<StartTimerPayload> onStartConsumer, Consumer<StartTimerPayload> onEndConsumer) {
        super(TurnEventType.START_TIMER, onStartConsumer, onEndConsumer);
        this.duration = duration;
    }

    @Override
    public synchronized void startEvent(){
        // If already ended, do not start again
        if (ended.get()) return;

        // invoke start callback immediately with payload
        startTime = System.currentTimeMillis();
        StartTimerPayload payload = new StartTimerPayload(startTime, duration);
        if (this.onStart != null) {
            this.onStart.accept(payload);
        }

        // schedule automatic end of the timer
        // if duration is <= 0, end immediately
        if (this.duration <= 0) {
            // call end immediately (but via scheduler to avoid reentrancy issues)
            SCHEDULER.schedule(() -> {
                synchronized (StartTimer.this) {
                    if (ended.compareAndSet(false, true)) {
                        if (StartTimer.this.onEnd != null) {
                            this.onEnd.accept(payload);
                        }
                    }
                }
            }, 0, TimeUnit.SECONDS);
            return;
        }

        // schedule the onEnd to run after duration seconds
        scheduledFuture = SCHEDULER.schedule(() -> {
            synchronized (StartTimer.this) {
                if (ended.compareAndSet(false, true)) {
                    if (StartTimer.this.onEnd != null) {
                        this.onEnd.accept(payload);
                    }
                }
            }
        }, this.duration, TimeUnit.MILLISECONDS);
    }

    @Override
    public synchronized void endEvent(){
        // Forcefully end the timer: cancel scheduled task (if any) and run onEnd once
        if (ended.compareAndSet(false, true)) {
            if (scheduledFuture != null && !scheduledFuture.isDone()) {
                scheduledFuture.cancel(false);
            }
            if (this.onEnd != null) {
                StartTimerPayload payload = new StartTimerPayload(this.startTime, this.duration);
                this.onEnd.accept(payload);
            }
        }
    }

}