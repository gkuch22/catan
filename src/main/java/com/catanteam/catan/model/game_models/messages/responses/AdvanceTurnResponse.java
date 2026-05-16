package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdvanceTurnResponse extends GeneralResponse {

    public AdvanceTurnResponse(String status, String nextPlayerId, int newTurnId,TurnPhase phase) {
        super(status, EventType.TURN_ADVANCED.name(),nextPlayerId,newTurnId,phase);
    }
    
    public AdvanceTurnResponse(String status) {
        this(status, null, 0,null);
    }
}