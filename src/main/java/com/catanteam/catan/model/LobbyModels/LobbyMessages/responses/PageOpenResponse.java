package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;
import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;

@Data
@EqualsAndHashCode(callSuper = true)
public class PageOpenResponse extends AbstractResponse {
    private PlayerLobbyState[] players;
    private PlayerLobbyState currentPlayer;    

    public PageOpenResponse(String status, PlayerLobbyState[] players, PlayerLobbyState currentPlayer) {
        super(status, LobbyEventType.PAGE_OPENED.getValue());
        this.players = players;
        this.currentPlayer = currentPlayer;
    }

    public PageOpenResponse(String status) {
        this(status, null, null);
    }
}
