package com.catanteam.catan.model.game_models.messages.responses;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.game_models.GameEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class FinishTurnResponse extends GeneralResponse {
    private String nextPlayerId;
    private int newVersion;

    public FinishTurnResponse(String status, String nextPlayerId, int newVersion) {
        super(status, GameEventType.TURN_FINISHED.getValue());
        this.nextPlayerId = nextPlayerId;
        this.newVersion = newVersion;
    }
    public FinishTurnResponse(String status) {
        this(status, null, 0);
    }
}