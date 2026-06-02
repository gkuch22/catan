package com.catanteam.catan.model.game_models.messages.responses;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;

import lombok.Data;
import lombok.EqualsAndHashCode;


// private String status;
// private String type;
// private String currentPlayerId;
// private int currentTurnId;
// private TurnPhase turnPhase;
// private long createdAtMs;

@Data
@EqualsAndHashCode(callSuper = true)
public class GameSyncResponse extends GeneralResponse {
    private TurnEvent.SyncData syncData;

    public GameSyncResponse(
        String status,
        EventType eventType,
        String currentPlayerId,
        int currentTurnId,
        TurnPhase turnPhase,
        TurnEvent.SyncData syncData
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId,turnPhase);
        this.syncData = syncData;
    }
}
