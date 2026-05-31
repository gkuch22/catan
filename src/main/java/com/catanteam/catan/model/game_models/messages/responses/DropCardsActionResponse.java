package com.catanteam.catan.model.game_models.messages.responses;

import java.util.List;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DropCardsActionResponse extends GeneralResponse {
    private final List<String> playerIds;

    public DropCardsActionResponse(
        String status,
        String currentPlayerId,
        int currentTurnId,
        EventType eventType,
        List<String> playerIds
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId, TurnPhase.DROP_CARDS_ACTION);
        this.playerIds = playerIds;
    }
}
