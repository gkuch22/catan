package com.catanteam.catan.service;

import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.FinishTurnResponseType;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EmptyEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimer;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.Hooks.StartTimerGameHooks;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

import org.springframework.stereotype.Service;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@Service
public class GameService {
    private final GameState gameState;
    private final List<TurnEvent> turnEvents;
    private final SimpMessagingTemplate simpMessagingTemplate;

    private final BlockingQueue<String> eventCompletionQueue = new LinkedBlockingQueue<>();
    private final GameContext gameContext;

    private volatile Thread gameLoopThread;

    public GameService(SimpMessagingTemplate simpMessagingTemplate) {
        this.gameState = new GameState();
        this.turnEvents = new ArrayList<>();
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.gameContext = new GameContext(this.gameState, simpMessagingTemplate, this.eventCompletionQueue);

        // this for testing purposes, will be removed later
        // this.copyPlayersToGameState(new PlayerLobbyState[] {
        //     new PlayerLobbyState("1", "Player 1"),
        //     new PlayerLobbyState("2", "Player 2"),
        // });
        this.__initializeTurnEvents();
        this.gameState.setVersion(1);
        this.gameState.setCurrentPlayerIndex(0);
        this.gameState.setCurrentTurn(new TurnState(this.turnEvents));
    }

    private void __initializeTurnEvents() {
        this.turnEvents.clear();
        this.turnEvents.add(new EmptyEvent());
        this.turnEvents.add(new StartTimer(5000, new StartTimerGameHooks()));
    }

    public void copyPlayersToGameState(PlayerLobbyState[] players) {
        System.out.println("Copying players to game state...");
        Map<String, Player> playerMap = new ConcurrentHashMap<>();
        for (PlayerLobbyState player : players) {
            playerMap.put(player.getId(), new Player(player.getName(), player.getId()));
        }
        this.gameState.setPlayers(playerMap);

        List<String> playerOrder = new ArrayList<>(playerMap.keySet());
        this.gameState.setPlayerOrder(playerOrder);
        this.gameState.setCurrentPlayerIndex(0);
        System.out.println("Players copied to game state: " + playerOrder);
    }

    public List<String> getPlayerOrder() {
        return this.gameState.getPlayerOrder();
    }

    public synchronized void startGameLoop() {
        System.out.println("Starting Game loop");
        if (gameLoopThread != null && gameLoopThread.isAlive()) {
            gameLoopThread.interrupt();
        }
        eventCompletionQueue.clear();

        gameLoopThread = new Thread(() -> {
            System.out.println("Game loop started");
            while (!Thread.currentThread().isInterrupted()) {
                TurnState turn = gameState.getCurrentTurn();
                if (turn == null) break;

                int idx = turn.getCurrentEventIndex();
                List<TurnEvent> events = turn.getTurnEvents();

                if (idx >= events.size()) {
                    // All events for this turn done — advance to next player
                    System.out.println("Turn complete, advancing to next player");
                    advanceTurn();
                    continue;
                }

                System.out.println("Starting event " + idx + ": " + events.get(idx).getType());
                events.get(idx).startEvent(gameContext);

                try {
                    // Block here until the event signals it is done
                    eventCompletionQueue.take();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }

                turn.setCurrentEventIndex(idx + 1);
            }
            System.out.println("Game loop stopped");
        });
        gameLoopThread.setDaemon(true);
        gameLoopThread.setName("game-loop");
        gameLoopThread.start();
    }

    private synchronized void advanceTurn() {
        int next = (gameState.getCurrentPlayerIndex() + 1) % gameState.getPlayerOrder().size();
        gameState.setCurrentPlayerIndex(next);
        gameState.setVersion(gameState.getVersion() + 1);

        __initializeTurnEvents();
        gameState.getCurrentTurn().setTurnEvents(this.turnEvents);
        gameState.getCurrentTurn().setCurrentEventIndex(0);

        // Broadcast turn change to all clients
        Map<String, Object> turnMsg = new java.util.HashMap<>();
        turnMsg.put("type", "TURN_ADVANCED");
        turnMsg.put("currentPlayerId", getCurrentPlayerId());
        turnMsg.put("version", getVersion());
        simpMessagingTemplate.convertAndSend("/topic/game", (Object) turnMsg);
    }

    public synchronized void endCurrentEvent() {
        TurnState turn = gameState.getCurrentTurn();
        if (turn == null) return;
        turn.endCurrentEvent(gameContext);
    }

    public String getCurrentPlayerId() {
        return gameState.getPlayerOrder().get(gameState.getCurrentPlayerIndex());
    }

    public int getVersion() {
        return gameState.getVersion();
    }

    public synchronized FinishTurnResponseType finishTurn(String playerId, int version) {
        TurnState turn = gameState.getCurrentTurn();
        if (turn == null) return FinishTurnResponseType.TURN_NOT_FINISHED;
        if (turn.getCurrentEventIndex() < turn.getTurnEvents().size()-1) {
            return FinishTurnResponseType.TURN_NOT_FINISHED;
        }

        if (version != gameState.getVersion()) {
            return FinishTurnResponseType.VERSION_MISMATCH;
        }
        String currentPlayerId = gameState.getPlayerOrder().get(gameState.getCurrentPlayerIndex());
        if (!playerId.equals(currentPlayerId)) {
            return FinishTurnResponseType.NOT_YOUR_TURN;
        }
        advanceTurn();
        return FinishTurnResponseType.OK;
    }
}

