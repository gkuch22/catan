package com.catanteam.catan.model.game_models.messages.requests;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.devcards.DevCard;

import lombok.Data;

@Data
public class UseDevCardRequest {
    private String playerId;
    private int turnId;
    private TurnPhase turnPhase;
    private DevCard devCard;
}
