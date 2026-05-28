package com.catanteam.catan.model.game_models.messages.requests;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;

@Data
public class KnightTakeResourceRequest {
    private String playerId;
    private int turnId;
    private TurnPhase turnPhase;
    private String targetPlayerId;
}
