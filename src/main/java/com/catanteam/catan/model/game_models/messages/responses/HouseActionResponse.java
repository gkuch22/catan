package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class HouseActionResponse extends GeneralResponse {
    public HouseActionResponse(
        String status,
        String currentPlayerId,
        int currentTurnId,
        EventType eventType
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId,TurnPhase.HOUSE_ACTION);
    }
}