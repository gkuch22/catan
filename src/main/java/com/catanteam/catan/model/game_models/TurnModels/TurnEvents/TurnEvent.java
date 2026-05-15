package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import java.util.Deque;
import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.EventAction;
import com.catanteam.catan.model.game_models.messages.responses.TimerMessage;
import com.catanteam.catan.model.game_models.messages.responses.TimerEventType;

import lombok.Data;

@Data
public class TurnEvent {
    // timer
    protected long duration; // in MilliSeconds
    protected long startTime; // in MilliSeconds

    // action Stack (top element is current action)
    protected Deque<EventAction> stack;

    // Game Context
    private GameContext ctx;

    private final AtomicBoolean completed = new AtomicBoolean(false);

    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(1);

    private transient ScheduledFuture<?> scheduledFuture;

    private final AtomicLong runId = new AtomicLong(0);

    public TurnEvent(long duration,List<EventAction> initActions,GameContext ctx){
        this.duration = duration;
        this.startTime = 0L;
        this.stack = new ArrayDeque<>();
        if (initActions != null) {
            for (int i = initActions.size() - 1; i >= 0; i--) {
                EventAction action = initActions.get(i);
                if (action != null) {
                    this.stack.push(action);
                }
            }
        }
        this.ctx = ctx;
        this.ctx.setTurnEvent(this);
    }

    public synchronized void startEvent(){
        if (completed.get()) {
            return;
        }

        EventAction currentAction = this.stack.peek();
        if (currentAction == null) {
            onComplete();
            return;
        }

        this.startTime = System.currentTimeMillis();
        this.sendTimerStartMessage(TimerEventType.TIMER_STARTED);
        scheduleCompletion(runId.incrementAndGet());
        currentAction.onStart(ctx);
    }

    private void sendTimerStartMessage(TimerEventType type){
        GameState state = ctx.getGameState();
        TimerMessage message = new TimerMessage(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId().get(),
            type,
            this.duration,
            this.startTime
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", message);
    }

    public synchronized void endAction(GameStep step){
        if (completed.get()) {
            return;
        }

        EventAction currentAction = this.stack.peek();
        if (currentAction == null) {
            onComplete();
            return;
        }

        if (!currentAction.validateAction(ctx, step)) {
            return;
        }

        currentAction.onComplete(ctx, EventCompletionReason.FORCE_END);
        this.stack.pop();

        EventAction nextAction = this.stack.peek();
        if (nextAction == null) {
            onComplete();
            return;
        }

        nextAction.onStart(ctx);
    }

    public synchronized void syncEvent(){
        if (completed.get() || this.startTime == 0L) {
            return;
        }
        long elapsed = System.currentTimeMillis() - this.startTime;
        if (elapsed >= this.duration) {
            completeOnTimeout(this.runId.get());
        }
    }

    public synchronized void insertAction(EventAction action, long duration){
        if (completed.get() || action == null) {
            return;
        }

        long now = System.currentTimeMillis();
        long elapsed = this.startTime == 0L ? 0L : Math.max(0L, now - this.startTime);
        long remaining = Math.max(0L, this.duration - elapsed);

        this.stack.push(action);

        this.duration = remaining + Math.max(0L, duration);
        this.startTime = now;
        action.onStart(ctx);
        scheduleCompletion(runId.incrementAndGet());
        this.sendTimerStartMessage(TimerEventType.TIMER_STARTED);
    }

    public synchronized EventAction getCurrAction(){
        return this.stack.peek();
    }


    private synchronized void onComplete(){
        if (!completed.compareAndSet(false, true)) {
            return;
        }
        runId.incrementAndGet();
        cancelScheduledFuture();
        while (!stack.isEmpty()) {
            EventAction action = stack.pop();
            if (action != null) {
                action.onComplete(ctx, EventCompletionReason.NATURAL_END);
            }
        }
        this.sendTimerStartMessage(TimerEventType.TIMER_FINISHED);
        ctx.signalEventComplete();
    }

    private synchronized void scheduleCompletion(long callbackRunId) {
        cancelScheduledFuture();
        long delay = Math.max(0L, duration);
        scheduledFuture = SCHEDULER.schedule(() -> completeOnTimeout(callbackRunId), delay, TimeUnit.MILLISECONDS);
    }

    private synchronized void completeOnTimeout(long callbackRunId) {
        if (completed.get() || callbackRunId != runId.get()) {
            return;
        }
        onComplete();
    }

    private void cancelScheduledFuture() {
        if (scheduledFuture != null && !scheduledFuture.isDone()) {
            scheduledFuture.cancel(true);
        }
        scheduledFuture = null;
    }
}
