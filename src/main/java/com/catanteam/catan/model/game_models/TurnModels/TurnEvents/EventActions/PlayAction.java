package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

public class PlayAction extends EventAction{
    public PlayAction(){
        super(TurnPhase.PLAYER_ACTION);
    }
}
