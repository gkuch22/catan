package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.Hooks.EventHooks;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public abstract class TurnEvent<T> {
    protected TurnPhase eventPhase;
    protected EventClassType eventClassType;
    protected EventHooks<T> hooks;

    public TurnEvent(TurnPhase eventPhase) {
        this.eventPhase = eventPhase;
        this.eventClassType = EventClassType.TIMER;
    }

    public abstract void startEvent(GameContext ctx);

    public abstract void endEvent(GameContext ctx);
}
