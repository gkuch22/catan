package com.catanteam.catan.model.game_models;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GameState {
    private Map<String, Player> players;
    private List<String> playerOrder;
    private AtomicInteger currentPlayerIndex = new AtomicInteger(0);
    private AtomicInteger turnId = new AtomicInteger(1);
    private TurnState currentTurn;

    public GameState(Map<String, Player> players, List<String> playerOrder) {
        this.players = players;
        this.playerOrder = playerOrder;
    }

    public int getCurrentPlayerIndex(){
        return this.currentPlayerIndex.get();
    }

    public void setCurrentPlayerIndex(int newValue){
        this.currentPlayerIndex.set(newValue);
    }

    public String getCurrentPlayerId(){
        return playerOrder.get(this.getCurrentPlayerIndex());
    }
}