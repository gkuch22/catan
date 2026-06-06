package com.catanteam.catan.model.game_models.messages.responses;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class GameLogEntry {
    private long sequence;
    private String id;
    private String type;
    private String message;
    private long createdAtMs;
    private int turnId;
    private String playerId;
    private String playerName;
    private String playerColor;
}
