package com.catanteam.catan.service;

import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;
import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.DiceAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.EventAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.HouseAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.AdvanceTurnResponseType;
import com.catanteam.catan.model.game_models.messages.responses.AdvanceTurnResponse;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import java.util.*;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static com.catanteam.catan.model.board_models.BoardConstants.PLAYER_COLORS;

@Slf4j
@Service
public class GameService {
    private final BoardService boardService;
    private final GameState gameState;
    private final List<TurnEvent> turnEvents;
    private final SimpMessagingTemplate simpMessagingTemplate;

    private final BlockingQueue<Long> eventCompletionQueue = new LinkedBlockingQueue<>();
    // private final GameContext gameContext;
    private final Set<String> readyPlayers;

    private volatile Thread gameLoopThread;

    public GameService(SimpMessagingTemplate simpMessagingTemplate,GameState state, BoardService boardService) {
        this.gameState = state;
        this.boardService = boardService;
        this.turnEvents = new ArrayList<>();
        this.simpMessagingTemplate = simpMessagingTemplate;
        // this.gameContext = new GameContext(this.gameState, simpMessagingTemplate, this.eventCompletionQueue);
        this.readyPlayers = new HashSet<>();
        this.gameLoopThread = null;

        // this for testing purposes, will be removed later
        // this.copyPlayersToGameState(new PlayerLobbyState[] {
        //     new PlayerLobbyState("1", "Player 1"),
        //     new PlayerLobbyState("2", "Player 2"),
        // });

        // turnId is initialised to 1 in the AtomicInteger field declaration
        this.gameState.setCurrentPlayerIndex(-1);
        this.gameState.setCurrentTurn(new TurnState(this.turnEvents));
    }

    private GameContext getGameContext(){
        return new GameContext(this.gameState, simpMessagingTemplate, this.eventCompletionQueue,this.boardService);
    }

    private void initializeInitTurnEvents(boolean distResources) {
        this.turnEvents.clear();
        
        // House part
        GameContext gamecontext = this.getGameContext();
        List<EventAction> houseEvents = new ArrayList<>();
        houseEvents.add(new HouseAction(distResources));
        this.turnEvents.add(new TurnEvent(30000, houseEvents, gamecontext));
    }

    private void initializeTurnEvents() {
        this.turnEvents.clear();
        
        // Dice part
        GameContext gamecontext = this.getGameContext();
        List<EventAction> diceTimeActions = new ArrayList<>();
        diceTimeActions.add(new DiceAction());
        this.turnEvents.add(new TurnEvent(30000, diceTimeActions, gamecontext));

        gamecontext = this.getGameContext();
        List<EventAction> playTimeActions = new ArrayList<>();
        playTimeActions.add(new PlayAction());
        this.turnEvents.add(new TurnEvent(100000, playTimeActions, gamecontext));
        

    }

    public synchronized void initializeGame(PlayerLobbyState[] players) {
        copyPlayersToGameState(players);
        resetGameStartReadiness();
    }

    public synchronized void copyPlayersToGameState(PlayerLobbyState[] players) {
        System.out.println("Copying players to game state...");
        Map<String, Player> playerMap = new ConcurrentHashMap<>();
        List<Color> colors = getPlayerColors(players.length);
        for (PlayerLobbyState player : players) {
            Player newPlayer = new Player(player.getName(), player.getId(), colors.removeLast());
            log.info("player {}", newPlayer);
            playerMap.put(player.getId(), newPlayer);
        }
        this.gameState.setPlayers(playerMap);

        List<String> playerOrder = new ArrayList<>(playerMap.keySet());
        Collections.shuffle(playerOrder);
        this.gameState.setPlayerOrder(playerOrder);
        this.gameState.setCurrentPlayerIndex(0);
        System.out.println("Players copied to game state: " + playerOrder);
    }

    private List<Color> getPlayerColors(int playerCount) {
      List<Color> colors = new ArrayList<>(List.of(PLAYER_COLORS));
      Collections.shuffle(colors);
      return colors.subList(0, playerCount);
    }

    public synchronized List<String> getPlayerOrder() {
        return this.gameState.getPlayerOrder();
    }

    public synchronized boolean gameLoopOn(){
        return this.gameLoopThread != null && this.gameLoopThread.isAlive();
    }

    public synchronized boolean markPlayerReadyAndStartIfNeeded(String playerId) {
        if (playerId == null || playerId.isBlank()) {
            return false;
        }

        if (!this.gameState.getPlayers().containsKey(playerId)) {
            return false;
        }

        this.readyPlayers.add(playerId);
        int totalPlayers = this.gameState.getPlayerOrder().size();
        if (totalPlayers == 0 || this.readyPlayers.size() < totalPlayers) {
            return false;
        }

        if (gameLoopThread != null && gameLoopThread.isAlive()) {
            return false;
        }

        this.readyPlayers.clear();
        startGameLoop();
        return true;
    }

    public synchronized void startGameLoop() {
        System.out.println("Starting Game loop");
        if (gameLoopThread != null && gameLoopThread.isAlive()) {
            gameLoopThread.interrupt();
        }
        eventCompletionQueue.clear();
        advanceTurn();
        gameLoopThread = new Thread(() -> {
            System.out.println("Game loop started");
            try {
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

                    long expectedTurnId = gameState.getTurnId();

                    // System.out.println("Starting event " + idx + ": " + events.get(idx).getEventPhase());
                    events.get(idx).startEvent();

                    try {
                        while (!Thread.currentThread().isInterrupted()) {
                            Long completionTurnId = eventCompletionQueue.take();
                            if (completionTurnId != null && completionTurnId == expectedTurnId) {
                                break;
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }

                    turn.setCurrentEventIndex(idx + 1);
                }
            } finally {
                synchronized (this) {
                    if (Thread.currentThread() == gameLoopThread) {
                        gameLoopThread = null;
                    }
                }
            }
            System.out.println("Game loop stopped");
        });
        gameLoopThread.setDaemon(true);
        gameLoopThread.setName("game-loop");
        gameLoopThread.start();
    }

    public synchronized void resetGameStartReadiness() {
        this.readyPlayers.clear();
    }

    public synchronized boolean markPlayerReadyAndShouldStart(String playerId) {
        return markPlayerReadyAndStartIfNeeded(playerId);
    }

    public synchronized TurnPhase getCurrentPhase(){
        return this.gameState.getCurrentPhase();
    }

    private synchronized void advanceTurn() {
        int next = (gameState.getCurrentPlayerIndex() + 1) % gameState.getPlayerOrder().size();
        gameState.setCurrentPlayerIndex(next);
        gameState.incTurnId();

        int cycle = this.gameState.getCycle();
        int turnId = this.gameState.getTurnId();
        
        if(turnId==0 || turnId==this.gameState.getPlayerCount()*2){
            this.gameState.setPlayerOrderDir(1);
            this.gameState.setCurrentPlayerIndex(0);
        }else if(turnId==this.gameState.getPlayerCount()){
            this.gameState.setPlayerOrderDir(-1);
            this.gameState.setCurrentPlayerIndex(turnId-1);
        }

        if(cycle==0){
            initializeInitTurnEvents(false);
        }else if(cycle==1){
            initializeInitTurnEvents(true);
        }else{
            initializeTurnEvents();
        }


        gameState.getCurrentTurn().setTurnEvents(this.turnEvents);
        gameState.getCurrentTurn().setCurrentEventIndex(0);

        System.out.println(gameState.getPlayerOrder());
        System.err.println("Current PlayerIndex: " + gameState.getCurrentPlayerIndex());
        System.err.println("Current Player: " + gameState.getPlayerOrder().get(gameState.getCurrentPlayerIndex()));

        // Broadcast turn change to all clients
        AdvanceTurnResponse response = new AdvanceTurnResponse(
            AdvanceTurnResponseType.OK.getValue(),
            this.getCurrentPlayerId(),
            this.getTurnId(),
            this.gameState.getCurrentColor(),
            null
        );
        simpMessagingTemplate.convertAndSend("/topic/game", (Object) response);
    }

    public synchronized AdvanceTurnResponseType endCurrentEvent(String playerId, int turnId,TurnPhase eventPhase) {
        if (turnId != gameState.getTurnId()) {
            return AdvanceTurnResponseType.TURN_ID_MISMATCH;
        }
        String currentPlayerId = gameState.getPlayerOrder().get(gameState.getCurrentPlayerIndex());
        if (!playerId.equals(currentPlayerId)) {
            return AdvanceTurnResponseType.NOT_YOUR_TURN;
        }
        
        TurnState turn = gameState.getCurrentTurn();
        TurnPhase currentEventPhase = turn.getCurrentEventPhase();
        if (currentEventPhase == null || currentEventPhase != eventPhase) {
            System.out.println("Event pahse: " + currentEventPhase + "   "+ eventPhase);
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }
        turn.endCurrentEvent(new GameStep(eventPhase, null));
        return AdvanceTurnResponseType.OK;
    }

    public synchronized void insertTurnEvent(int index, TurnEvent turnEvent) {
        TurnState currentTurn = gameState.getCurrentTurn();
        if (currentTurn == null || turnEvent == null) {
            return;
        }

        currentTurn.insertTurnEvent(index, turnEvent);
    }

    public synchronized String getCurrentPlayerId() {
        return gameState.getPlayerOrder().get(gameState.getCurrentPlayerIndex());
    }

    public synchronized int getTurnId() {
        return gameState.getTurnId();
    }

    public synchronized String getCurrentColor(){
        return this.gameState.getCurrentColor();
    }

    // public synchronized AdvanceTurnResponseType finishTurn(String playerId, int version) {
        
    //     advanceTurn();
    //     return AdvanceTurnResponseType.OK;
    // }
}
