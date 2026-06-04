package com.catanteam.catan.model.game_models.devcards.handlers;

import java.util.List;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.KnightMoveRobberAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.KnightTakeResourceAction;
import com.catanteam.catan.model.game_models.achievements.AchievementData;
import com.catanteam.catan.model.game_models.achievements.AchievementType;
import com.catanteam.catan.model.game_models.devcards.DevHandler;

public class KnightHandler implements DevHandler {
    private static final long KNIGHT_ACTION_DURATION_MS = 30_000L;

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
        
        Player currentPlayer = gameState.getPlayers().get(gameState.getCurrentPlayerId());
        if (currentPlayer == null) {
            return;
        }
        currentPlayer.incKnightsUsed();

        ctx.getAchievemnts().get(AchievementType.LARGEST_ARMY).acheive(
            new AchievementData(ctx, currentPlayer.getId())
        );

        turnEvents.get(currentEventIndex).insertActions(
            List.of(new KnightTakeResourceAction(), new KnightMoveRobberAction()),
            KNIGHT_ACTION_DURATION_MS
        );
    }
}
