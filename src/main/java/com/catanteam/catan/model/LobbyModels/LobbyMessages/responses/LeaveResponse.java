package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class LeaveResponse extends AbstractResponse {
    private String playerId;

    public LeaveResponse(String status, String playerId) {
        super(status, LobbyEventType.LEAVE.getValue());
        this.playerId = playerId;
    }

    public LeaveResponse(String status) {
        this(status, null);
    }
}

