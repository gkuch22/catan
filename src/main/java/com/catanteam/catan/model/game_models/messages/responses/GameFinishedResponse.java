package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class GameFinishedResponse extends GeneralResponse {

    public GameFinishedResponse(
        String status,
        String currentPlayerId,
        int currentTurnId,
        TurnPhase turnPhase
    ) {
        super(status, EventType.GAME_FINISHED.name(), currentPlayerId, currentTurnId, turnPhase);
    }
}
