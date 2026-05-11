package com.catanteam.catan.service;

import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.FinishTurnResponseType;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EmptyEvent;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;

import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimer;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.HandlerFunctions.TimerHandler;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import java.util.Map;
import java.util.HashMap;

@Service
public class GameService {
    private final GameState gameState;
    private final List<TurnEvent> turnEvents;
    private final SimpMessagingTemplate simpMessagingTemplate;

    public GameService(SimpMessagingTemplate simpMessagingTemplate) {
        this.gameState = new GameState();
        this.turnEvents = new ArrayList<>();
        this.simpMessagingTemplate = simpMessagingTemplate;

        this.turnEvents.add(new EmptyEvent());
        // Initialize timer handler
        TimerHandler timerHandler = new TimerHandler(simpMessagingTemplate);
        this.turnEvents.add(new StartTimer(5000, timerHandler::handleStart, timerHandler::handleEnd));

         // this for testing purposes, will be removed later
         this.copyPlayersToGameState(new PlayerLobbyState[] {
             new PlayerLobbyState("1", "Player 1"),
             new PlayerLobbyState("2", "Player 2"),
             // new PlayerLobbyState("3", "Player 3"),
             // new PlayerLobbyState("4", "Player 4")
         });
         this.gameState.setVersion(1);
         this.gameState.setCurrentPlayerIndex(0);
         this.gameState.setCurrentTurn(new TurnState(this.turnEvents));
    }
    
    public void copyPlayersToGameState(PlayerLobbyState[] players) {
        System.out.println("Copying players to game state...");
        Map<String, Player> playerMap = new ConcurrentHashMap<>();
        for (PlayerLobbyState player : players) {
            playerMap.put(player.getId(), new Player(player.getName(), player.getId()));
        }
        this.gameState.setPlayers(playerMap);

        // shuffle player order and set it in game state
        List<String> playerOrder = new ArrayList<>(playerMap.keySet());
        // Collections.shuffle(playerOrder);
        this.gameState.setPlayerOrder(playerOrder);
        this.gameState.setCurrentPlayerIndex(0);
        System.out.println("Players copied to game state: " + playerOrder);
    }

    public List<String> getPlayerOrder() {
        return this.gameState.getPlayerOrder();
    }

    private FinishTurnResponseType validateFinishTurnRequest(String playerId, int version) {
        if (version != this.gameState.getVersion()) {
            System.out.println("Version mismatch: request version " + version + " does not match game state version " + this.gameState.getVersion());
            return FinishTurnResponseType.VERSION_MISMATCH;
        }

        int currentPlayerIdxInOrder = this.gameState.getCurrentPlayerIndex();
        String currentPlayerId = this.gameState.getPlayerOrder().get(currentPlayerIdxInOrder);
        if (!playerId.equals(currentPlayerId)) {
            System.out.println("Invalid player ID: " + playerId + " is not the current player (" + currentPlayerId + ")");
            return FinishTurnResponseType.NOT_YOUR_TURN;
        }

        return FinishTurnResponseType.OK;
    }

    public synchronized FinishTurnResponseType finishTurn(String playerId, int version) {
        FinishTurnResponseType isValid = validateFinishTurnRequest(playerId, version);
        if (isValid != FinishTurnResponseType.OK) {
            return isValid;
        }

        int currentPlayerIndex = this.gameState.getCurrentPlayerIndex();
        currentPlayerIndex = (currentPlayerIndex + 1) % this.gameState.getPlayerOrder().size();
        this.gameState.setCurrentPlayerIndex(currentPlayerIndex);

        this.gameState.setVersion(this.gameState.getVersion() + 1);

        return FinishTurnResponseType.OK;
    }

    public void startTurn() {
        this.gameState.getCurrentTurn().setCurrentEventIndex(0);
    }


    public synchronized void startCurrentEvent() {
        if (this.gameState.getCurrentTurn() == null) return;
        // Start the current event. StartTimer instances handle their own scheduling (onEnd)
        this.gameState.getCurrentTurn().startCurrentEvent();
    }

    public synchronized void endCurrentEvent() {
        if (this.gameState.getCurrentTurn() == null) return;
        this.gameState.getCurrentTurn().endCurrentEvent();
    }

    public String getCurrentPlayerId() {
        int currentPlayerIndex = this.gameState.getCurrentPlayerIndex();
        return this.gameState.getPlayerOrder().get(currentPlayerIndex);
    }

    public int getVersion() {
        return this.gameState.getVersion();
    }

 }