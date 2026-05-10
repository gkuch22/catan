package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class GameStartedResponse extends AbstractResponse {
    private String[] playerIds;
    private int version;
    private String currentPlayerId;

    public GameStartedResponse(String status, String[] playerIds, int version, String currentPlayerId) {
        super(status, LobbyEventType.START.getValue());
        this.playerIds = playerIds;
        this.version = version;
        this.currentPlayerId = currentPlayerId;
    }

    public GameStartedResponse(String status) {
        this(status, null, -1, null);
    }
}

