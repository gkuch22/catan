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
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.EventAction;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.TimerMessage;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
public class TurnEvent {

    @Data
    @AllArgsConstructor
    public static class SyncData{
        private long duration;
        private long startTime;
        private long serverTime;
        private long elapsedTime;
        private long remainingTime;
        private EventAction.ActionSyncData actionData;
    }

    // timer
    protected long duration; // in MilliSeconds
    protected long startTime; // in MilliSeconds

    // action Qeque (top element is current action)
    protected Deque<EventAction> events;

    // Game Context
    private GameContext ctx;

    private final AtomicBoolean completed = new AtomicBoolean(false);

    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(1);

    private transient ScheduledFuture<?> scheduledFuture;

    private final AtomicLong runId = new AtomicLong(0);

    public TurnEvent(long duration,List<EventAction> initActions,GameContext ctx){
        this.duration = duration;
        this.startTime = 0L;
        this.events = new ArrayDeque<>();
        if (initActions != null) {
            for (int i = initActions.size() - 1; i >= 0; i--) {
                EventAction action = initActions.get(i);
                if (action != null) {
                    this.events.push(action);
                }
            }
        }
        this.ctx = ctx;
        this.ctx.setTurnEvent(this);
    }

    public synchronized SyncData getSyncData(){
        EventAction currentAction = this.getCurrAction();
        EventAction.ActionSyncData data = currentAction == null ? null : currentAction.getSyncData();
        long serverTime = System.currentTimeMillis();
        long elapsedTime = this.startTime == 0L ? 0L : Math.max(0L, serverTime - this.startTime);
        long remainingTime = Math.max(0L, this.duration - elapsedTime);

        return new SyncData(
            this.getDuration(),
            this.getStartTime(),
            serverTime,
            elapsedTime,
            remainingTime,
            data
        );
    }

    public synchronized void startEvent(int turnId, int eventIndex){
        if (completed.get()) {
            return;
        }

        EventAction currentAction = this.events.peek();
        if (currentAction == null) {
            onComplete();
            return;
        }

        this.startTime = System.currentTimeMillis();
        this.sendTimerStartMessage(EventType.TIMER_STARTED);
        scheduleCompletion(runId.incrementAndGet(), turnId, eventIndex);
        currentAction.onStart(ctx);
    }

    public synchronized void startEvent(){
        startEvent(ctx.getGameState().getTurnId(), ctx.getGameState().getCurrentTurn().getCurrentEventIndex());
    }

    private void sendTimerStartMessage(EventType type){
        GameState state = ctx.getGameState();
        TurnPhase currentPhase = getEventPhase();
        TimerMessage message = new TimerMessage(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            type,
            currentPhase,
            this.duration,
            this.startTime
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", message);
    }

    public synchronized boolean endAction(GameStep step){
        if (completed.get()) {
            return false;
        }

        EventAction currentAction = this.events.peek();
        if (currentAction == null) {
            onComplete();
            return false;
        }

        if (!currentAction.validateAction(ctx, step)) {
            return false;
        }

        currentAction.onComplete(ctx, EventCompletionReason.FORCE_END,step.getMetaData());
        this.events.pop();

        EventAction nextAction = this.events.peek();
        if (nextAction == null) {
            onComplete();
            return true;
        }

        nextAction.onStart(ctx);
        return true;
    }

    public synchronized void syncEvent(){
        if (completed.get() || this.startTime == 0L) {
            return;
        }
        long elapsed = System.currentTimeMillis() - this.startTime;
        if (elapsed >= this.duration) {
            ctx.signalEventTimeout(ctx.getGameState().getTurnId(), ctx.getGameState().getCurrentTurn().getCurrentEventIndex());
        }
    }

    public synchronized void insertAction(EventAction action, long duration){
        if (completed.get() || action == null) {
            return;
        }

        insertActions(List.of(action), duration);
    }

    public synchronized void insertActions(List<EventAction> actions, long duration){
        if (completed.get() || actions == null || actions.isEmpty()) {
            return;
        }

        List<EventAction> validActions = actions.stream()
            .filter(action -> action != null)
            .toList();
        if (validActions.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        long elapsed = this.startTime == 0L ? 0L : Math.max(0L, now - this.startTime);
        long remaining = Math.max(0L, this.duration - elapsed);

        for (EventAction action : validActions) {
            this.events.push(action);
        }

        this.duration = remaining + Math.max(0L, duration);
        this.startTime = now;
        EventAction currentAction = this.events.peek();
        if (currentAction != null) {
            currentAction.onStart(ctx);
        }
        scheduleCompletion(runId.incrementAndGet(), ctx.getGameState().getTurnId(), ctx.getGameState().getCurrentTurn().getCurrentEventIndex());
        this.sendTimerStartMessage(EventType.TIMER_STARTED);
    }

    public synchronized EventAction getCurrAction(){
        return this.events.peek();
    }


    private synchronized void onComplete(){
        if (!completed.compareAndSet(false, true)) {
            return;
        }
        runId.incrementAndGet();
        cancelScheduledFuture();
        while (!events.isEmpty()) {
            EventAction action = events.pop();
            if (action != null) {
                action.onComplete(ctx, EventCompletionReason.NATURAL_END,null);
            }
        }
        this.sendTimerStartMessage(EventType.TIMER_FINISHED);
        ctx.signalEventFinished(ctx.getGameState().getTurnId(), ctx.getGameState().getCurrentTurn().getCurrentEventIndex());
    }

    private synchronized void scheduleCompletion(long callbackRunId, int turnId, int eventIndex) {
        cancelScheduledFuture();
        long delay = Math.max(0L, duration);
        scheduledFuture = SCHEDULER.schedule(() -> signalTimeout(callbackRunId, turnId, eventIndex), delay, TimeUnit.MILLISECONDS);
    }

    private synchronized void signalTimeout(long callbackRunId, int turnId, int eventIndex) {
        if (completed.get() || callbackRunId != runId.get()) {
            return;
        }
        ctx.signalEventTimeout(turnId, eventIndex);
    }

    public synchronized boolean completeOnTimeout() {
        if (completed.get()) {
            return false;
        }
        onComplete();
        return true;
    }

    private void cancelScheduledFuture() {
        if (scheduledFuture != null && !scheduledFuture.isDone()) {
            scheduledFuture.cancel(true);
        }
        scheduledFuture = null;
    }

    public synchronized TurnPhase getEventPhase(){
        EventAction currentAction = this.events.peek();
        if (currentAction != null) {
            return currentAction.getTurnPhase();
        }
        return null;
    }

}
