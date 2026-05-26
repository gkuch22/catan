package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class MonopolyActionResponse extends GeneralResponse {
    public MonopolyActionResponse(
        String status,
        String currentPlayerId,
        int currentTurnId,
        EventType eventType
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId, TurnPhase.MONOPOLY_ACTION);
    }
}
