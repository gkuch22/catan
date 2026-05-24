package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;

public class PlayAction extends EventAction{
    public PlayAction(){
        super(TurnPhase.PLAYER_ACTION);
    }

    @Override
    public boolean validateAction(GameContext ctx, GameStep step){
        return true;
    }
}
