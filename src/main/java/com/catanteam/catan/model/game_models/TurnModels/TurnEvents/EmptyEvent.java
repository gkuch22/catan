package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnEventType;

public class EmptyEvent extends TurnEvent {
    public EmptyEvent() {
        super(TurnEventType.EMPTY_EVENT);
    }

    @Override
    public void startEvent(GameContext ctx) {
        ctx.signalEventComplete();
    }

    @Override
    public void endEvent(GameContext ctx) {
        ctx.signalEventComplete();
    }
}