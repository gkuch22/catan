package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.GeneralResponse;

public class PlayAction extends EventAction{
    public PlayAction(){
        super(TurnPhase.PLAYER_ACTION);
    }

    public void onStart(GameContext ctx){
        GameState state = ctx.getGameState();
        GeneralResponse response = new GeneralResponse(
            "ok",
            EventType.PLAYER_ACTION_STARTED.name(),
            state.getCurrentPlayerId(),
            state.getTurnId(),
            TurnPhase.PLAYER_ACTION
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", response);
    }


    @Override
    public boolean validateAction(GameContext ctx, GameStep step){
        return true;
    }
}
