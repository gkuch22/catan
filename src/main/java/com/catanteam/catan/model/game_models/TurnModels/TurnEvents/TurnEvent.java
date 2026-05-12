package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import lombok.Data;

@Data
public abstract class TurnEvent {
    protected TurnPhase type;

    public TurnEvent(TurnPhase type) {
        this.type = type;
    }

    public abstract void startEvent(GameContext ctx);

    public abstract void endEvent(GameContext ctx);
}
