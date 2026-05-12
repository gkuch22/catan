package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.Hooks;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimerPayload;
import com.catanteam.catan.model.game_models.messages.responses.StartTimerResponse;

import java.util.HashMap;
import java.util.Map;

public class StartTimerGameHooks implements EventHooks<StartTimerPayload> {
    @Override
    public void onStart(GameContext ctx, StartTimerPayload payload) {
        GameState state = ctx.getGameState();
        int currentTurnId = state.getTurnId().get();

        StartTimerResponse res = new StartTimerResponse(
            "ok",
            state.getCurrentPlayerId(),
            currentTurnId, 
            payload.getDuration(), 
            payload.getStartTime(),
            payload.getTurnPhase()
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", (Object) res);
    }

    @Override
    public void onComplete(GameContext ctx, StartTimerPayload payload, EventCompletionReason reason) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", reason == EventCompletionReason.FORCE_END
            ? "START_TIMER_FORCED_END"
            : "START_TIMER_COMPLETED");
        msg.put("startTime", payload.getStartTime());
        msg.put("duration", payload.getDuration());
        msg.put("endedAt", System.currentTimeMillis());
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", (Object) msg);

        // Example state mutation triggered by this event.
        // ctx.getGameState().getTurnId().incrementAndGet();
    }
}
