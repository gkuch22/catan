package com.catanteam.catan.model.game_models;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum GameEventType {
    TURN_ADVANCED("TURN_ADVANCED"),
    EVENT_HAPPENED("EVENT_HAPPENED");

    private final String value;

    public String getValue() {
        return value;
    }
}
