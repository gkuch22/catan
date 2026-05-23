package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import java.util.concurrent.ThreadLocalRandom;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.messages.responses.DiceResponse;
import com.catanteam.catan.model.game_models.messages.responses.EventType;

public class DiceAction extends EventAction{
    public DiceAction(){
        super(TurnPhase.DICE_ACTION);
    }

    @Override
    public void onStart(GameContext ctx){
        GameState state = ctx.getGameState();
        DiceResponse response = new DiceResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId().get(),
            EventType.DICE_TOBE_ROLLED,
            0,
            0
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", response);
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason){
        GameState state = ctx.getGameState();
        int firstDie = ThreadLocalRandom.current().nextInt(1, 7);
        int secondDie = ThreadLocalRandom.current().nextInt(1, 7);
        DiceResponse response = new DiceResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId().get(),
            EventType.DICE_ROLLED,
            firstDie,
            secondDie
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", response);

        int total = firstDie + secondDie;
        ctx.getBoardService().distributeResources(total);
    }

    @Override
    public boolean validateAction(GameContext ctx, GameStep step){
        return true;
    }
}
