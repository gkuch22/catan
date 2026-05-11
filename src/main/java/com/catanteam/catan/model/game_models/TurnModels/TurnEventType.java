package com.catanteam.catan.model.game_models.TurnModels;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum TurnEventType {
    START_TIMER("START_TIMER"),
    DICE_ROLLED("DICE_ROLLED"),
    RESOURCES_DISTRIBUTED("RESOURCES_DISTRIBUTED"),
    PLAYER_ACTION("PLAYER_ACTION"),
    EMPTY_EVENT("EMPTY_EVENT");

    private final String value;

    public String getValue() {
        return value;
    }
}