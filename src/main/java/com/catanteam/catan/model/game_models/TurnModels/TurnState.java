package com.catanteam.catan.model.game_models.TurnModels;

import lombok.Data;
import java.util.List;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;

@Data
public class TurnState {
    private List<TurnEvent<?>> turnEvents;
    private int currentEventIndex;

    public TurnState(List<TurnEvent<?>> turnEvents) {
        this.turnEvents = turnEvents;
        this.currentEventIndex = 0;
    }

    public void endCurrentEvent(GameContext ctx) {
        if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
            turnEvents.get(currentEventIndex).endEvent(ctx);
        }
    }

    public void startCurrentEvent(GameContext ctx) {
        if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
            turnEvents.get(currentEventIndex).startEvent(ctx);
        }
    }

    public TurnPhase getCurrentEventType() {
        if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
            return turnEvents.get(currentEventIndex).getType();
        }
        return null; // or throw an exception if you prefer
    }

}