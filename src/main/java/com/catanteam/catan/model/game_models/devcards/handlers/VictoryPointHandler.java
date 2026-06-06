package com.catanteam.catan.model.game_models.devcards.handlers;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.devcards.DevHandler;

public class VictoryPointHandler implements DevHandler{

    public static class VictoryPointData extends DevHandler.DevMetaData {
        int points;
    }

    @Override
    public void handleDev(GameContext ctx){
        GameState gameState = ctx.getGameState();
        Player currentPlayer = gameState.getPlayers().get(gameState.getCurrentPlayerId());
        if (currentPlayer == null) {
            return;
        }

        currentPlayer.incVictoryPoints();
    }

}
