package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.Hooks;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventType;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimerPayload;
import com.catanteam.catan.model.game_models.messages.responses.StartTimerResponse;

public class StartTimerGameHooks implements EventHooks<StartTimerPayload> {
    @Override
    public void onStart(GameContext ctx, StartTimerPayload payload) {
        GameState state = ctx.getGameState();
        int currentTurnId = state.getTurnId().get();

        StartTimerResponse res = new StartTimerResponse(
            "ok",
            state.getCurrentPlayerId(),
            currentTurnId, 
            EventType.TIMER_STARTED,
            payload.getDuration(), 
            payload.getStartTime(),
            payload.getTurnPhase()
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", (Object) res);
    }

    @Override
    public void onComplete(GameContext ctx, StartTimerPayload payload, EventCompletionReason reason) {
        GameState state = ctx.getGameState();
        int currentTurnId = state.getTurnId().get();

        StartTimerResponse res = new StartTimerResponse(
            "ok",
            state.getCurrentPlayerId(),
            currentTurnId, 
            EventType.TIMER_FINISHED,
            payload.getDuration(), 
            payload.getStartTime(),
            payload.getTurnPhase()
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", (Object) res);
    }
}
