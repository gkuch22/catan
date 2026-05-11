package com.catanteam.catan.model.game_models.messages.responses;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.game_models.GameEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdvanceTurnResponse extends GeneralResponse {

    public AdvanceTurnResponse(String status, String nextPlayerId, int newVersion) {
        super(status, GameEventType.TURN_ADVANCED.getValue(),nextPlayerId,newVersion);
    }
    
    public AdvanceTurnResponse(String status) {
        this(status, null, 0);
    }
}