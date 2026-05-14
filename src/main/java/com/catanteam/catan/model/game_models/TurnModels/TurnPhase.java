package com.catanteam.catan.model.game_models.TurnModels;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum TurnPhase {
    START_TIMER("START_TIMER"),
    DICE_ROLLED("DICE_ROLLED"),
    RESOURCES_DISTRIBUTED("RESOURCES_DISTRIBUTED"),
    EMPTY_EVENT("EMPTY_EVENT"),
    PLAYER_ACTION("PLAYER_ACTION_TIMER"),
    DICE_TIMER("DICE_TIMER");

    private final String value;

    public String getValue() {
        return value;
    }
}