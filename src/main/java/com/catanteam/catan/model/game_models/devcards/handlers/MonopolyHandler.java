package com.catanteam.catan.model.game_models.devcards.handlers;

import java.util.List;

import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.MonopolyAction;
import com.catanteam.catan.model.game_models.devcards.DevHandler;

public class MonopolyHandler implements DevHandler{
    private static final long MONOPOLY_ACTION_DURATION_MS = 10_000L;

    public static class MonopolyData extends DevHandler.DevMetaData {
        Resource resource;
    }

    @Override
    public void handleDev(GameContext ctx){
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

        turnEvents.get(currentEventIndex).insertAction(new MonopolyAction(), MONOPOLY_ACTION_DURATION_MS);
    }

}
