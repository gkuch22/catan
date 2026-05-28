package com.catanteam.catan.model.game_models.devcards.handlers;

import java.util.List;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.YearOfPlentyAction;
import com.catanteam.catan.model.game_models.devcards.DevHandler;

public class YearOfPlentyHandler implements DevHandler {
    private static final long YEAR_OF_PLENTY_ACTION_DURATION_MS = 10_000L;

    @Override
    public void handleDev(GameContext ctx) {
        if (ctx == null || ctx.getGameState() == null) {
            return;
        }

        GameState gameState = ctx.getGameState();
        TurnState currentTurn = gameState.getCurrentTurn();
        if (currentTurn == null) {
            return;
        }

        List<TurnEvent> turnEvents = currentTurn.getTurnEvents();
        int currentEventIndex = currentTurn.getCurrentEventIndex();
        if (turnEvents == null || currentEventIndex < 0 || currentEventIndex >= turnEvents.size()) {
            return;
        }

        turnEvents.get(currentEventIndex).insertAction(
            new YearOfPlentyAction(),
            YEAR_OF_PLENTY_ACTION_DURATION_MS
        );
    }
}
