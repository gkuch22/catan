package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class GameStartedResponse extends AbstractResponse {
    private String[] playerIds;

    public GameStartedResponse(String status, String[] playerIds) {
        super(status, LobbyEventType.START.getValue());
        this.playerIds = playerIds;
    }

    public GameStartedResponse(String status) {
        this(status, null);
    }
}

