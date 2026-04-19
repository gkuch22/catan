package com.catanteam.catan.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class LobbyMessage {
    // Message types: JOIN, LEAVE, READY, START
    private String type;
    private String playerId;
    private String playerName;
    private boolean ready;
}
