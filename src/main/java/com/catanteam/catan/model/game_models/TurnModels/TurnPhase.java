package com.catanteam.catan.model.game_models.TurnModels;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum TurnPhase {
    EMPTY_EVENT("EMPTY_EVENT"),
    PLAYER_ACTION("PLAYER_ACTION_TIMER"),
    DICE_ACTION("DICE_ACTION"),
    ROAD_ACTION("ROAD_ACTION"),
    HOUSE_ACTION("HOUSE_ACTION");


    private final String value;

    public String getValue() {
        return value;
    }
}