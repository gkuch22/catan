package com.catanteam.catan.model.game_models;
import lombok.Data;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Component;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import lombok.AllArgsConstructor;

@Data
@AllArgsConstructor
@Component
public class GameState {
    @Data
    @AllArgsConstructor
    public static class DiceRoll {
        private int firstDie;
        private int secondDie;
        private int total;
        private String playerColor;
    }

    private Map<String, Player> players;
    private List<String> playerOrder;
    private int playerOrderDir = 1;
    private AtomicInteger currentPlayerIndex = new AtomicInteger(0);
    private AtomicInteger turnId = new AtomicInteger(-1);
    private TurnState currentTurn;
    private DiceRoll lastDiceRoll;
    private GameStage stage = GameStage.LOBBY;
    private boolean finished = false;
    private String winnerPlayerId;
    private long finishedAtMs;
    private AtomicLong publicEventSequence = new AtomicLong(0L);


    public GameState(Map<String, Player> players, List<String> playerOrder) {
        this.players = players;
        this.playerOrder = playerOrder;
    }

    public GameState(){
        players = new HashMap<>();
        playerOrder = new LinkedList<>();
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

    public TurnPhase getCurrentPhase(){
        return this.currentTurn.getCurrentEventPhase();
    }

    public String getCurrentColor(){
        if (this.playerOrder == null || this.playerOrder.isEmpty() || this.players == null) {
            return null;
        }

        Player currentPlayer = this.players.get(getCurrentPlayerId());
        if (currentPlayer != null && currentPlayer.getColor() != null) {
            return currentPlayer.getColor().name();
        }

        return null;
    }

    public int getPlayerCount(){
        return this.playerOrder.size();
    }

    public int getCycle(){
        return this.turnId.get()/getPlayerCount();
    }

    public int getTurnId(){
        return this.turnId.get();
    }

    public int incTurnId(){
        return this.turnId.incrementAndGet();
    }

    public long nextPublicEventSequence() {
        return this.publicEventSequence.incrementAndGet();
    }

    public long getPublicEventSequence() {
        return this.publicEventSequence.get();
    }

    public void resetPublicEventSequence() {
        this.publicEventSequence.set(0L);
    }
}
