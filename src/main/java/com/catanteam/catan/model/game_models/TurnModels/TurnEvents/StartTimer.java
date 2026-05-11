package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnEventType;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.Hooks.EventHooks;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Data
@EqualsAndHashCode(callSuper = true)
public class StartTimer extends TurnEvent {
    private final int duration;
    private long startTime;
    private final EventHooks<StartTimerPayload> hooks;

    // shared scheduler for all StartTimer instances
    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(1);

    // handle to the scheduled task so endEvent can cancel it
    private transient ScheduledFuture<?> scheduledFuture;

    // guards against running completion logic more than once
    private final AtomicBoolean ended = new AtomicBoolean(false);

    public StartTimer(TurnEventType type,int duration) {
        this(type,duration, EventHooks.emptyHook());
    }

    public StartTimer(TurnEventType type,int duration, EventHooks<StartTimerPayload> hooks) {
        super(type);
        this.duration = duration;
        this.hooks = hooks == null ? EventHooks.emptyHook() : hooks;
    }

    @Override
    public synchronized void startEvent(GameContext ctx) {
        if (ended.get()) return;
        startTime = System.currentTimeMillis();
        StartTimerPayload payload = new StartTimerPayload(startTime, duration);
        hooks.onStart(ctx, payload);
        System.out.println("Timer started: " + startTime + ", duration: " + duration + "ms");

        if (this.duration <= 0) {
            SCHEDULER.schedule(() -> complete(ctx), 0, TimeUnit.MILLISECONDS);
            return;
        }

        scheduledFuture = SCHEDULER.schedule(() -> complete(ctx), this.duration, TimeUnit.MILLISECONDS);
    }

    private synchronized void complete(GameContext ctx) {
        if (ended.compareAndSet(false, true)) {
            System.out.println("Timer ended: " + System.currentTimeMillis());
            hooks.onComplete(ctx, new StartTimerPayload(startTime, duration), EventCompletionReason.NATURAL_END);
            ctx.signalEventComplete();
        }
    }

    @Override
    public synchronized void endEvent(GameContext ctx) {
        // Force-end the timer: cancel the scheduled task and signal completion once
        if (ended.compareAndSet(false, true)) {
            if (scheduledFuture != null && !scheduledFuture.isDone()) {
                scheduledFuture.cancel(false);
            }
            System.out.println("Timer force-ended at: " + System.currentTimeMillis());
            hooks.onComplete(ctx, new StartTimerPayload(startTime, duration), EventCompletionReason.FORCE_END);
            ctx.signalEventComplete();
        }
    }
}
