package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;

public abstract class EventAction {
    public void onStart(GameContext ctx){}

    public void onComplete(GameContext ctx, EventCompletionReason reason){}

    public boolean validateAction(GameContext ctx, GameStep step){
        return true;
    }
}
