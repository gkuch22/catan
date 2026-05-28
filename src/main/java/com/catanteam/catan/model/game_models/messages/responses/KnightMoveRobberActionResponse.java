package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class KnightMoveRobberActionResponse extends GeneralResponse {
    public KnightMoveRobberActionResponse(
        String status,
        String currentPlayerId,
        int currentTurnId,
        EventType eventType
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId, TurnPhase.KNIGHT_MOVE_ROBBER_ACTION);
    }
}
