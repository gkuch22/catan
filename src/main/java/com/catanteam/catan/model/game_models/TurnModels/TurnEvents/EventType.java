package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum EventType {
    TIMER_STARTED("TIMER_STARTED"),
    TIMER_FINISHED("TIMER_FINISHED");

    private final String value;

    public String getValue() {
        return value;
    }
}