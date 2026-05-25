package com.catanteam.catan.model.game_models.devcards.handlers;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.devcards.DevHandler;

public class VictoryPointHandler implements DevHandler{

    public static class VictoryPointData extends DevHandler.DevMetaData {
        int points;
    }

    @Override
    public void handleDev(GameContext ctx){
        // pause turnChange
        
    }

}
