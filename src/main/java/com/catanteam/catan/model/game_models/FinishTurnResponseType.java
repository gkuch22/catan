package com.catanteam.catan.model.game_models;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum FinishTurnResponseType {
    OK("OK"),
    VERSION_MISMATCH("VERSION_MISMATCH"),
    NOT_YOUR_TURN("NOT_YOUR_TURN"),
    TURN_NOT_FINISHED("TURN_NOT_FINISHED");

    private final String value;

    public String getValue() {
        return value;
    }
}