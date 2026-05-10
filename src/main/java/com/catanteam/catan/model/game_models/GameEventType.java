package com.catanteam.catan.model.game_models;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum GameEventType {
    TURN_FINISHED("TURN_FINISHED");

    private final String value;

    public String getValue() {
        return value;
    }
}
