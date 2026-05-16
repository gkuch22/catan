package com.catanteam.catan.model.LobbyModels;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum LobbyEventType {
    JOIN("JOIN"),
    LEAVE("LEAVE"),
    PAGE_OPENED("PAGE_OPENED"),
    READY("READY"),
    GAME_STARTED("GAME_STARTED"),
    START("START"),
    ACK("ACK");

    private final String value;

    public String getValue() {
        return value;
    }
}
