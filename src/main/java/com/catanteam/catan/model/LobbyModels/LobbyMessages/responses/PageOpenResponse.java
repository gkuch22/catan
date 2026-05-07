package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;
import com.catanteam.catan.model.Player;

@Data
@EqualsAndHashCode(callSuper = true)
public class PageOpenResponse extends AbstractResponse {
    private Player[] players;
    private Player currentPlayer;    

    public PageOpenResponse(String status, Player[] players, Player currentPlayer) {
        super(status, LobbyEventType.PAGE_OPENED.getValue());
        this.players = players;
        this.currentPlayer = currentPlayer;
    }

    public PageOpenResponse(String status) {
        this(status, null, null);
    }
}
