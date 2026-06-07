package com.catanteam.catan.model.game_models.messages.responses;

import lombok.Data;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

@Data
public class GeneralResponse {
    private String status;
    private String type;
    private String currentPlayerId;
    private int currentTurnId;
    private TurnPhase turnPhase;
    private long createdAtMs;
    private long publicEventSequence;

    public GeneralResponse(String status, String type, String currentPlayerId, int currentTurnId, TurnPhase turnPhase) {
        this.status = status;
        this.type = type;
        this.currentPlayerId = currentPlayerId;
        this.currentTurnId = currentTurnId;
        this.turnPhase = turnPhase;
        this.createdAtMs = System.currentTimeMillis();
        this.publicEventSequence = 0L;
    }
}
