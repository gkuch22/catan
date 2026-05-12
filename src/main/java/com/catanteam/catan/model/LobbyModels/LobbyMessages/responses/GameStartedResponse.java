package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class GameStartedResponse extends AbstractResponse {
    private String[] playerIds;
    private int turnId;
    private String currentPlayerId;

    public GameStartedResponse(String status, String[] playerIds, int turnId, String currentPlayerId) {
        super(status, LobbyEventType.START.getValue());
        this.playerIds = playerIds;
        this.turnId = turnId;
        this.currentPlayerId = currentPlayerId;
    }

    public GameStartedResponse(String status) {
        this(status, null, -1, null);
    }
}

