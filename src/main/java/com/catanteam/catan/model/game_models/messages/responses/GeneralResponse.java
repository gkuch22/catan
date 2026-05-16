package com.catanteam.catan.model.game_models.messages.responses;

import lombok.Data;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.AllArgsConstructor;

@Data
@AllArgsConstructor
public class GeneralResponse {
    private String status;
    private String type;
    private String currentPlayerId;
    private int currentTurnId;
    private TurnPhase turnPhase;
}