package com.catanteam.catan.model.game_models.TurnModels;

import lombok.Data;
import java.util.List;

import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;

@Data
public class TurnState {
    // private String playerId;
    // private int version;

    // events that happens at the start of the turn, for example: 
    // dice roll, resources distribution, etc. can be used for rendering animations on the frontend
    // Start timer=5s, dice roll, resource distribution, start play timer=60s, player_action
    private List<TurnEvent> turnEvents;
    private int currentEventIndex;

    public TurnState(List<TurnEvent> turnEvents) {
        this.turnEvents = turnEvents;
        this.currentEventIndex = 0;
    }

    public void endCurrentEvent() {
        if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
            turnEvents.get(currentEventIndex).endEvent();
            currentEventIndex++;
        }
    }

    public void startCurrentEvent() {
        if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
            turnEvents.get(currentEventIndex).startEvent();
        }
    }
}