package com.catanteam.catan.model.game_models.messages.requests;

public class GameReadyRequest {
    private String playerId;

    public GameReadyRequest() {
    }

    public GameReadyRequest(String playerId) {
        this.playerId = playerId;
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }
}
