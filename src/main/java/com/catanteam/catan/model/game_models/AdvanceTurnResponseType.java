package com.catanteam.catan.model.game_models;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum AdvanceTurnResponseType {
    OK("OK"),
    TURN_ID_MISMATCH("TURN_ID_MISMATCH"),
    NOT_YOUR_TURN("NOT_YOUR_TURN"),
    STRICT_EVENT("STRICT_EVENT"); // if player tries to end events is are not allowed to end forcefully

    private final String value;

    public String getValue() {
        return value;
    }
}