package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReadyResponse extends AbstractResponse {
    private String playerId;

    public ReadyResponse(String status, String playerId) {
        super(status, LobbyEventType.READY.getValue());
        this.playerId = playerId;
    }

    public ReadyResponse(String status) {
        this(status, null);
    }
}

