package com.catanteam.catan.model.game_models.messages.responses;

import java.util.List;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class KnightTakeResourceActionResponse extends GeneralResponse {
    private final List<String> targetPlayerIds;

    public KnightTakeResourceActionResponse(
        String status,
        String currentPlayerId,
        int currentTurnId,
        EventType eventType,
        List<String> targetPlayerIds
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId, TurnPhase.KNIGHT_TAKE_RESOURCE_ACTION);
        this.targetPlayerIds = targetPlayerIds;
    }
}
