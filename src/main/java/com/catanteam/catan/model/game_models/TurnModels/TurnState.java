package com.catanteam.catan.model.game_models.TurnModels;

import lombok.Data;
import java.util.List;

import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;

@Data
public class TurnState {
    private List<TurnEvent> turnEvents;
    private int currentEventIndex;

    public TurnState(List<TurnEvent> turnEvents) {
        this.turnEvents = turnEvents;
        this.currentEventIndex = 0;
    }

    public synchronized int getCurrentEventIndex(){
        return currentEventIndex;
    }

    public synchronized void setCurrentEventIndex(int newVal){
        currentEventIndex = newVal;
    }

    public synchronized void endCurrentEvent() {
        if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
            turnEvents.get(currentEventIndex).endAction(new GameStep());
        }
    }

    public synchronized void startCurrentEvent() {
        if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
            turnEvents.get(currentEventIndex).startEvent();
        }
    }

    public synchronized void insertTurnEvent(int index, TurnEvent turnEvent) {
        if (turnEvent == null) {
            return;
        }

        if (index < 0 || index > turnEvents.size()) {
            throw new IndexOutOfBoundsException("TurnEvent index out of range: " + index);
        }

        turnEvents.add(index, turnEvent);
        if (index <= currentEventIndex) {
            currentEventIndex++;
        }
    }

    // public synchronized TurnPhase getCurrentEventPhase() {
    //     if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
    //         return turnEvents.get(currentEventIndex).getEventPhase();
    //     }
    //     return null; // or throw an exception if you prefer
    // }

    // public synchronized EventClassType getCurrentEventClassType(){
    //     if (currentEventIndex >= 0 && currentEventIndex < turnEvents.size()) {
    //         return turnEvents.get(currentEventIndex).getEventClassType();
    //     }
    //     return null;
    // }

}