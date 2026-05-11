package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.TurnModels.TurnEventType;

public class EmptyEvent extends TurnEvent<Void> {
    public EmptyEvent() {
        super(TurnEventType.EMPTY_EVENT, null, null);
    }   

    @Override
    public void startEvent() {}

    @Override
    public void endEvent() {}

}