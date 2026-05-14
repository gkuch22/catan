package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum EventClassType {
    TIMER("TIMER"),
    DICE("DICE");

    private final String value;

    public String getValue() {
        return value;
    }
}