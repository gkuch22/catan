package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class JoinResponse extends AbstractResponse {
    private String playerId;
    private String playerName; 

    public JoinResponse(String status, String playerId, String playerName) {
        super(status, LobbyEventType.JOIN.getValue());
        this.playerId = playerId;
        this.playerName = playerName;
    }

    public JoinResponse(String status) {
        this(status, null, null);
    }
}

