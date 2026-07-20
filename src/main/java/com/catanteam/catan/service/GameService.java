package com.catanteam.catan.service;

import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;
import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.board_models.Edge;
import com.catanteam.catan.model.board_models.House;
import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.board_models.ResourceBank;
import com.catanteam.catan.model.board_models.Road;
import com.catanteam.catan.model.board_models.Vertex;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameStage;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.PlayerFinishStats;
import com.catanteam.catan.model.game_models.PlayerGameStats;
import com.catanteam.catan.model.game_models.Shop;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.DiceAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.DropCardsAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.EventAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.HouseAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.achievements.Achievement;
import com.catanteam.catan.model.game_models.achievements.AchievementType;
import com.catanteam.catan.model.game_models.achievements.LargestArmyAchievement;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement.LongestRoadTriggerType;
import com.catanteam.catan.model.game_models.devcards.DevCard;
import com.catanteam.catan.model.game_models.devcards.DevCardOrginizer;
import com.catanteam.catan.model.game_models.devcards.DevCardUseResult;
import com.catanteam.catan.model.game_models.devcards.DevHandler;
import com.catanteam.catan.model.game_models.devcards.DevBank;
import com.catanteam.catan.model.game_models.devcards.OwnedDevCard;
import com.catanteam.catan.model.game_models.AdvanceTurnResponseType;
import com.catanteam.catan.model.game_models.messages.responses.AdvanceTurnResponse;
import com.catanteam.catan.model.game_models.messages.responses.BankStateResponse;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.GameFinishedResponse;
import com.catanteam.catan.model.game_models.messages.responses.GameSyncResponse;
import com.catanteam.catan.model.game_models.messages.responses.GeneralResponse;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Supplier;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static com.catanteam.catan.model.board_models.BoardConstants.PLAYER_COLORS;

@Slf4j
@Service
public class GameService {
    private static final String SCOREBOARD_TOPIC_PREFIX = "/game/scoreboard/";
    private static final Duration FINISH_SHUTDOWN_DELAY = Duration.ofMinutes(1);

    private interface GameCommand {
        void execute();
    }

    private final BoardService boardService;
    private final GameState gameState;
    private final List<TurnEvent> turnEvents;
    private final SimpMessagingTemplate simpMessagingTemplate;
    private final DevCardOrginizer devCardOrginizer;
    private final DevBank devCardBank;
    private final GameLogService gameLogService;
    private final GameShutdownService shutdownService;

    private final BlockingQueue<GameCommand> commandQueue = new LinkedBlockingQueue<>();
    private final Set<String> readyPlayers;
    private final Map<AchievementType,Achievement> achievements;
    // private final
    private volatile Thread gameLoopThread;

    @Autowired
    public GameService(
        SimpMessagingTemplate simpMessagingTemplate,
        GameState state, BoardService boardService,
        DevCardOrginizer orginizer,
        GameLogService gameLogService,
        GameShutdownService shutdownService
    ) {
        this.gameState = state;
        this.boardService = boardService;
        this.turnEvents = new ArrayList<>();
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.gameLogService = gameLogService;
        this.shutdownService = shutdownService;
        this.readyPlayers = new HashSet<>();
        this.gameLoopThread = null;
        this.devCardOrginizer = orginizer;
        this.devCardBank = new DevBank();
        this.achievements = new HashMap<>(Map.of(
            AchievementType.LARGEST_ARMY, new LargestArmyAchievement(),
            AchievementType.LONGEST_ROAD, new LongestRoadAchievement()
        ));

        // turnId is initialised to 1 in the AtomicInteger field declaration
        this.gameState.setCurrentPlayerIndex(-1);
        this.gameState.setCurrentTurn(new TurnState(this.turnEvents));
    }

    public GameService(
        SimpMessagingTemplate simpMessagingTemplate,
        GameState state,
        BoardService boardService,
        DevCardOrginizer orginizer
    ) {
        this(
            simpMessagingTemplate,
            state,
            boardService,
            orginizer,
            new GameLogService(simpMessagingTemplate, state),
            GameShutdownService.noop()
        );
    }

    private GameContext getGameContext(){
        return new GameContext(this.gameState, simpMessagingTemplate, this.boardService,
            this.gameLogService, this.achievements, new GameCommandSink() {
            @Override
            public void submitEventTimeout(int turnId, int eventIndex) {
                GameService.this.submitEventTimeout(turnId, eventIndex);
            }

            @Override
            public void submitEventFinished(int turnId, int eventIndex) {
                GameService.this.submitEventFinished(turnId, eventIndex);
            }
        });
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
        this.turnEvents.add(new TurnEvent(90000, playTimeActions, gamecontext));
        

    }

    public synchronized void initializeGame(PlayerLobbyState[] players) {
        copyPlayersToGameState(players);
        resetGameStartReadiness();
    }

    public synchronized void copyPlayersToGameState(PlayerLobbyState[] players) {
        log.info("copying {} players to game state", players.length);
        this.shutdownService.cancelScheduledShutdown();
        this.gameState.resetPublicEventSequence();
        Map<String, Player> playerMap = new ConcurrentHashMap<>();
        List<Color> colors = getPlayerColors(players.length);
        for (PlayerLobbyState player : players) {
            Player newPlayer = new Player(player.getName(), player.getId(), colors.removeLast());
            log.info("player {}", newPlayer);
            playerMap.put(player.getId(), newPlayer);
        }
        this.gameState.setPlayers(playerMap);
        this.gameLogService.clear();

        List<String> playerOrder = new ArrayList<>(playerMap.keySet());
        Collections.shuffle(playerOrder);
        this.gameState.setPlayerOrder(playerOrder);
        this.gameState.setCurrentPlayerIndex(0);
        this.gameState.setFinished(false);
        this.gameState.setStage(GameStage.GAME);
        this.gameState.setWinnerPlayerId(null);
        this.gameState.setFinishedAtMs(0L);
        log.info("players copied to game state in order {}", playerOrder);
    }

    public synchronized GameStage getGameStage() {
        return this.gameState.getStage();
    }

    public synchronized long getFinishedAtMs() {
        return this.gameState.getFinishedAtMs();
    }

    public long getFinishShutdownDelayMs() {
        return FINISH_SHUTDOWN_DELAY.toMillis();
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
        log.info("starting game loop");
        if (gameLoopThread != null && gameLoopThread.isAlive()) {
            gameLoopThread.interrupt();
        }
        commandQueue.clear();
        gameLoopThread = new Thread(() -> {
            log.info("game loop started");
            try {
                advanceTurn();
                while (!Thread.currentThread().isInterrupted()) {
                    if (gameState.isFinished()) {
                        break;
                    }

                    processPendingCommands();
                    if (gameState.isFinished()) {
                        break;
                    }

                    TurnState turn = gameState.getCurrentTurn();
                    if (turn == null) break;

                    int idx = turn.getCurrentEventIndex();
                    List<TurnEvent> events = turn.getTurnEvents();

                    if (idx >= events.size()) {
                        // All events for this turn done — advance to next player
                        log.info("turn complete, advancing to next player");
                        advanceTurn();
                        continue;
                    }

                    int expectedTurnId = gameState.getTurnId();

                    log.info("starting event {} with phase {}", idx, events.get(idx).getEventPhase());
                    events.get(idx).startEvent(expectedTurnId, idx);
                    try {
                        waitForEventToFinish(expectedTurnId, idx);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            } finally {
                synchronized (this) {
                    if (Thread.currentThread() == gameLoopThread) {
                        gameLoopThread = null;
                    }
                }
            }
            log.info("game loop stopped");
        });
        gameLoopThread.setDaemon(true);
        gameLoopThread.setName("game-loop");
        gameLoopThread.start();
    }

    private void processPendingCommands() {
        GameCommand command;
        while ((command = commandQueue.poll()) != null) {
            executeCommand(command);
        }
    }

    private void waitForEventToFinish(int expectedTurnId, int expectedEventIndex) throws InterruptedException {
        while (!Thread.currentThread().isInterrupted()) {
            if (gameState.isFinished()) {
                return;
            }

            if (hasMovedPastEvent(expectedTurnId, expectedEventIndex)) {
                return;
            }

            GameCommand command = commandQueue.take();
            executeCommand(command);
        }
    }

    private void executeCommand(GameCommand command) {
        synchronized (this) {
            command.execute();
        }
    }

    private <T> CompletableFuture<T> submitCommand(Supplier<T> command, T gameNotRunningResult) {
        if (!gameLoopOn()) {
            log.error("game command rejected because game loop is not running");
            return CompletableFuture.completedFuture(gameNotRunningResult);
        }

        CompletableFuture<T> result = new CompletableFuture<>();
        commandQueue.offer(() -> result.complete(command.get()));
        return result;
    }

    private boolean hasMovedPastEvent(int expectedTurnId, int expectedEventIndex) {
        if (gameState.getTurnId() != expectedTurnId) {
            return true;
        }

        TurnState turn = gameState.getCurrentTurn();
        return turn == null || turn.getCurrentEventIndex() != expectedEventIndex;
    }

    private boolean isCurrentEvent(int expectedTurnId, int expectedEventIndex) {
        if (gameState.getTurnId() != expectedTurnId) {
            return false;
        }

        TurnState turn = gameState.getCurrentTurn();
        return turn != null && turn.getCurrentEventIndex() == expectedEventIndex;
    }

    private AdvanceTurnResponseType validateCurrentTurnAndPhase(int turnId, TurnPhase eventPhase) {
        if (gameState.isFinished()) {
            log.error("turn request violated game-finished rule");
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        if (!gameLoopOn()) {
            log.error("turn request violated game-loop rule: game loop is not running");
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        if (turnId != gameState.getTurnId()) {
            log.error(
                "turn request violated turn-id rule: requestedTurnId={}, currentTurnId={}",
                turnId,
                gameState.getTurnId()
            );
            return AdvanceTurnResponseType.TURN_ID_MISMATCH;
        }

        TurnPhase currentPhase = gameState.getCurrentPhase();
        if (currentPhase == null || currentPhase != eventPhase) {
            log.error(
                "turn request violated phase rule: requestedPhase={}, currentPhase={}",
                eventPhase,
                currentPhase
            );
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        return AdvanceTurnResponseType.OK;
    }

    private AdvanceTurnResponseType validateCurrentPlayerTurnAndPhase(String playerId, int turnId, TurnPhase eventPhase) {
        AdvanceTurnResponseType turnValidation = validateCurrentTurnAndPhase(turnId, eventPhase);
        if (turnValidation != AdvanceTurnResponseType.OK) {
            return turnValidation;
        }

        if (playerId == null || !playerId.equals(gameState.getCurrentPlayerId())) {
            log.error(
                "turn request violated player rule: requestedPlayerId={}, currentPlayerId={}",
                playerId,
                gameState.getCurrentPlayerId()
            );
            return AdvanceTurnResponseType.NOT_YOUR_TURN;
        }

        return AdvanceTurnResponseType.OK;
    }

    private boolean phaseIsOneOf(TurnPhase phase, TurnPhase... allowedPhases) {
        if (phase == null) {
            return false;
        }

        for (TurnPhase allowedPhase : allowedPhases) {
            if (phase == allowedPhase) {
                return true;
            }
        }
        return false;
    }

    private void finishEventIfStillCurrent(int expectedTurnId, int expectedEventIndex) {
        if (gameState.isFinished()) {
            return;
        }

        if (gameState.getTurnId() != expectedTurnId) {
            return;
        }

        TurnState turn = gameState.getCurrentTurn();
        if (turn == null || turn.getCurrentEventIndex() != expectedEventIndex) {
            return;
        }

        turn.setCurrentEventIndex(expectedEventIndex + 1);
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
        if (gameState.isFinished()) {
            return;
        }
        boardService.cancelAllOffers();

        int next = (gameState.getCurrentPlayerIndex() + 1) % gameState.getPlayerOrder().size();
        gameState.setCurrentPlayerIndex(next);
        gameState.incTurnId();
        gameState.setLastDiceRoll(null);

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

        log.info(
            "advanced turn: playerOrder={}, currentPlayerIndex={}, currentPlayer={}",
            gameState.getPlayerOrder(),
            gameState.getCurrentPlayerIndex(),
            gameState.getPlayerOrder().get(gameState.getCurrentPlayerIndex())
        );

        // Broadcast turn change to all clients
        AdvanceTurnResponse response = new AdvanceTurnResponse(
            AdvanceTurnResponseType.OK.getValue(),
            this.getCurrentPlayerId(),
            this.getTurnId(),
            this.gameState.getCurrentColor(),
            this.getCurrentPhase()
        );
        publishScoreboards();
        publishPublicGameMessage(response);
        gameLogService.record(
            "TURN_ADVANCED",
            gameLogService.playerName(this.getCurrentPlayerId()) + "'s turn started",
            this.getCurrentPlayerId()
        );
    }

    public synchronized CompletableFuture<AdvanceTurnResponseType> submitEndCurrentEvent(String playerId, int turnId, TurnPhase eventPhase) {
        AdvanceTurnResponseType preflight = validateCurrentPlayerTurnAndPhase(playerId, turnId, eventPhase);
        if (preflight != AdvanceTurnResponseType.OK) {
            return CompletableFuture.completedFuture(preflight);
        }
        if (!phaseIsOneOf(eventPhase, TurnPhase.DICE_ACTION, TurnPhase.PLAYER_ACTION)) {
            return CompletableFuture.completedFuture(AdvanceTurnResponseType.OK);
        }

        return submitCommand(
            () -> endCurrentEventIfAllowed(playerId, turnId, eventPhase),
            AdvanceTurnResponseType.PHASE_MISMATCH
        );
    }

    private AdvanceTurnResponseType endCurrentEventIfAllowed(String playerId, int turnId, TurnPhase eventPhase) {
        AdvanceTurnResponseType validation = validateCurrentPlayerTurnAndPhase(playerId, turnId, eventPhase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }
        if (!phaseIsOneOf(eventPhase, TurnPhase.DICE_ACTION, TurnPhase.PLAYER_ACTION)) {
            return AdvanceTurnResponseType.OK;
        }

        return endCurrentEventInternal(playerId, turnId, eventPhase, null);
    }

    public synchronized CompletableFuture<AdvanceTurnResponseType> submitCurrentAction(String playerId, int turnId, TurnPhase eventPhase, StepMetaData metaData) {
        AdvanceTurnResponseType preflight = validateCurrentPlayerTurnAndPhase(playerId, turnId, eventPhase);
        if (preflight != AdvanceTurnResponseType.OK) {
            return CompletableFuture.completedFuture(preflight);
        }

        return submitCommand(
            () -> submitCurrentActionInternal(playerId, turnId, eventPhase, metaData),
            AdvanceTurnResponseType.PHASE_MISMATCH
        );
    }

    private AdvanceTurnResponseType submitCurrentActionInternal(String playerId, int turnId, TurnPhase eventPhase, StepMetaData metaData) {
        AdvanceTurnResponseType validation = validateCurrentPlayerTurnAndPhase(playerId, turnId, eventPhase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }

        return endCurrentEventInternal(playerId, turnId, eventPhase, metaData);
    }

    private AdvanceTurnResponseType endCurrentEventInternal(String playerId, int turnId,TurnPhase eventPhase, StepMetaData metaData) {
        if (gameState.isFinished()) {
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        if (turnId != gameState.getTurnId()) {
            log.error(
                "cannot end current event due to turn-id mismatch: requestedTurnId={}, currentTurnId={}",
                turnId,
                gameState.getTurnId()
            );
            return AdvanceTurnResponseType.TURN_ID_MISMATCH;
        }
        String currentPlayerId = gameState.getPlayerOrder().get(gameState.getCurrentPlayerIndex());
        if (!playerId.equals(currentPlayerId)) {
            log.error(
                "cannot end current event because it is not player's turn: requestedPlayerId={}, currentPlayerId={}",
                playerId,
                currentPlayerId
            );
            return AdvanceTurnResponseType.NOT_YOUR_TURN;
        }
        
        TurnState turn = gameState.getCurrentTurn();
        TurnPhase currentEventPhase = turn.getCurrentEventPhase();
        if (currentEventPhase == null || currentEventPhase != eventPhase) {
            log.error("event phase mismatch: currentPhase={}, requestedPhase={}", currentEventPhase, eventPhase);
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }
        turn.endCurrentEvent(new GameStep(eventPhase, metaData));
        checkGameFinished();
        return AdvanceTurnResponseType.OK;
    }

    public synchronized CompletableFuture<AdvanceTurnResponseType> submitDropCards(String playerId, int turnId, TurnPhase eventPhase, DropCardsAction.DropCardsMetaData metaData) {
        AdvanceTurnResponseType preflight = validateDropCardsRequest(playerId, turnId, eventPhase);
        if (preflight != AdvanceTurnResponseType.OK) {
            return CompletableFuture.completedFuture(preflight);
        }

        return submitCommand(
            () -> dropCardsInternal(playerId, turnId, eventPhase, metaData),
            AdvanceTurnResponseType.PHASE_MISMATCH
        );
    }

    private AdvanceTurnResponseType validateDropCardsRequest(String playerId, int turnId, TurnPhase eventPhase) {
        if (playerId == null || !gameState.getPlayers().containsKey(playerId)) {
            log.error("drop cards violated player rule: unknownPlayerId={}", playerId);
            return AdvanceTurnResponseType.NOT_YOUR_TURN;
        }

        AdvanceTurnResponseType validation = validateCurrentTurnAndPhase(turnId, eventPhase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }

        if (turnId != gameState.getTurnId()) {
            log.error(
                "drop cards violated turn-id rule: requestedTurnId={}, currentTurnId={}",
                turnId,
                gameState.getTurnId()
            );
            return AdvanceTurnResponseType.TURN_ID_MISMATCH;
        }

        if (eventPhase != TurnPhase.DROP_CARDS_ACTION) {
            log.error("drop cards violated request-phase rule: requestedPhase={}", eventPhase);
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        TurnPhase currentPhase = gameState.getCurrentPhase();
        TurnState turn = gameState.getCurrentTurn();
        if (currentPhase == null || currentPhase != TurnPhase.DROP_CARDS_ACTION) {
            log.error("drop cards violated current-phase rule: currentPhase={}", currentPhase);
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        List<TurnEvent> events = turn.getTurnEvents();
        int currentEventIndex = turn.getCurrentEventIndex();
        if (events == null || currentEventIndex < 0 || currentEventIndex >= events.size()) {
            log.error(
                "drop cards violated event-index rule: currentEventIndex={}, eventCount={}",
                currentEventIndex,
                events == null ? null : events.size()
            );
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        EventAction currentAction = events.get(currentEventIndex).getCurrAction();
        if (!(currentAction instanceof DropCardsAction)) {
            log.error(
                "drop cards violated action-type rule: currentAction={}",
                currentAction == null ? null : currentAction.getClass().getSimpleName()
            );
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        return AdvanceTurnResponseType.OK;
    }

    private AdvanceTurnResponseType dropCardsInternal(String playerId, int turnId, TurnPhase eventPhase, DropCardsAction.DropCardsMetaData metaData) {
        AdvanceTurnResponseType validation = validateDropCardsRequest(playerId, turnId, eventPhase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }

        TurnState turn = gameState.getCurrentTurn();
        if (turn == null) {
            log.error("drop cards cannot complete because current turn is null");
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }
        turn.endCurrentEvent(new GameStep(TurnPhase.DROP_CARDS_ACTION, metaData));

        return AdvanceTurnResponseType.OK;
    }

    public synchronized void insertTurnEvent(int index, TurnEvent turnEvent) {
        TurnState currentTurn = gameState.getCurrentTurn();
        if (currentTurn == null || turnEvent == null) {
            return;
        }

        currentTurn.insertTurnEvent(index, turnEvent);
    }

    public synchronized void submitEventTimeout(int turnId, int eventIndex) {
        if (!gameLoopOn() || !isCurrentEvent(turnId, eventIndex)) {
            return;
        }
        commandQueue.offer(() -> completeCurrentEventOnTimeout(turnId, eventIndex));
    }

    public synchronized void submitEventFinished(int turnId, int eventIndex) {
        if (!gameLoopOn() || !isCurrentEvent(turnId, eventIndex)) {
            return;
        }
        commandQueue.offer(() -> finishEventIfStillCurrent(turnId, eventIndex));
    }

    private void completeCurrentEventOnTimeout(int turnId, int eventIndex) {
        if (gameState.isFinished()) {
            return;
        }

        if (gameState.getTurnId() != turnId) {
            return;
        }

        TurnState turn = gameState.getCurrentTurn();
        if (turn == null || turn.getCurrentEventIndex() != eventIndex) {
            return;
        }

        List<TurnEvent> events = turn.getTurnEvents();
        if (eventIndex < 0 || eventIndex >= events.size()) {
            return;
        }

        events.get(eventIndex).completeOnTimeout();
        checkGameFinished();
        publishScoreboards();
    }

    public synchronized AdvanceTurnResponseType submitBuildHouse(int row, int col, String playerId, int turnId,TurnPhase phase) {
        if (gameState.isFinished()) {
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        AdvanceTurnResponseType preflight = validateBuildHouseRequest(row, col, playerId, turnId, phase);
        if (preflight != AdvanceTurnResponseType.OK) {
            return preflight;
        }
        commandQueue.offer(() -> buildHouseIfValid(row, col, playerId, turnId, phase));
        return AdvanceTurnResponseType.OK;
    }

    public synchronized AdvanceTurnResponseType submitUpgradeHouse(int row, int col, String playerId, int turnId,TurnPhase phase) {
        if (gameState.isFinished()) {
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        AdvanceTurnResponseType preflight = validateUpgradeHouseRequest(row, col, playerId, turnId, phase);
        if (preflight != AdvanceTurnResponseType.OK) {
            return preflight;
        }
        commandQueue.offer(() -> upgradeHouseIfValid(row, col, playerId, turnId, phase));
        return AdvanceTurnResponseType.OK;
    }

    public synchronized AdvanceTurnResponseType submitBuildRoad(int row, int col, String playerId, int turnId,TurnPhase phase) {
        if (gameState.isFinished()) {
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        AdvanceTurnResponseType preflight = validateBuildRoadRequest(row, col, playerId, turnId, phase);
        if (preflight != AdvanceTurnResponseType.OK) {
            return preflight;
        }
        commandQueue.offer(() -> buildRoadIfValid(row, col, playerId, turnId, phase));
        return AdvanceTurnResponseType.OK;
    }

    private AdvanceTurnResponseType validateBuildHouseRequest(int row, int col, String playerId, int turnId, TurnPhase phase) {
        AdvanceTurnResponseType validation = validateCurrentPlayerTurnAndPhase(playerId, turnId, phase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }
        if (!phaseIsOneOf(phase, TurnPhase.HOUSE_ACTION, TurnPhase.PLAYER_ACTION)) {
            log.error(
                "build house violated phase rule: requestedPhase={}, allowedPhases=[{}, {}]",
                phase,
                TurnPhase.HOUSE_ACTION,
                TurnPhase.PLAYER_ACTION
            );
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }
        if (!boardService.canBuildHouse(row, col, playerId)) {
            log.error("build house violated board rule: vertex[{}][{}], playerId={}", row, col, playerId);
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        return AdvanceTurnResponseType.OK;
    }

    private AdvanceTurnResponseType validateUpgradeHouseRequest(int row, int col, String playerId, int turnId, TurnPhase phase) {
        AdvanceTurnResponseType validation = validateCurrentPlayerTurnAndPhase(playerId, turnId, phase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }
        if (phase != TurnPhase.PLAYER_ACTION) {
            log.error(
                "upgrade house violated phase rule: requestedPhase={}, allowedPhase={}",
                phase,
                TurnPhase.PLAYER_ACTION
            );
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }
        if (!boardService.canUpgradeHouse(row, col, playerId)) {
            log.error("upgrade house violated board rule: vertex[{}][{}], playerId={}", row, col, playerId);
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        return AdvanceTurnResponseType.OK;
    }

    private AdvanceTurnResponseType validateBuildRoadRequest(int row, int col, String playerId, int turnId, TurnPhase phase) {
        AdvanceTurnResponseType validation = validateCurrentPlayerTurnAndPhase(playerId, turnId, phase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }
        if (!phaseIsOneOf(phase, TurnPhase.ROAD_ACTION, TurnPhase.PLAYER_ACTION)) {
            log.error(
                "build road violated phase rule: requestedPhase={}, allowedPhases=[{}, {}]",
                phase,
                TurnPhase.ROAD_ACTION,
                TurnPhase.PLAYER_ACTION
            );
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }
        if (!boardService.canBuildRoad(row, col, playerId)) {
            log.error("build road violated board rule: edge[{}][{}], playerId={}", row, col, playerId);
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        return AdvanceTurnResponseType.OK;
    }

    private void buildHouseIfValid(int row, int col, String playerId, int turnId, TurnPhase phase) {
        if (gameState.isFinished()) {
            return;
        }

        AdvanceTurnResponseType validation = validateBuildHouseRequest(row, col, playerId, turnId, phase);
        if (validation != AdvanceTurnResponseType.OK) {
            log.error("queued build house command rejected with result {}", validation);
            return;
        }

        if (this.gameState.getCycle() < 2){
            boardService.buildHouse(row, col, playerId);
            triggerLongestRoadAchievementIfHouseBuilt(playerId, row, col);
            checkGameFinished();
            publishScoreboards();
            return;
        }


        // check if user has enough resources
        Player player = this.gameState.getPlayers().get(playerId);
        if(!player.hasResources(Shop.HOUSE_PRICE)){
            log.error("player {} has not enough resources", playerId);
            return;
        }

        ResourceBank resourceBank = this.boardService.resourceBank;
        resourceBank.giveResources(Shop.HOUSE_PRICE);
        player.dropResources(Shop.HOUSE_PRICE);

        boardService.buildHouse(row, col, playerId);
        triggerLongestRoadAchievementIfHouseBuilt(playerId, row, col);
        boardService.publishResources(player);
        publishBankInternal();
        checkGameFinished();
        publishScoreboards();
    }

    private void upgradeHouseIfValid(int row, int col, String playerId, int turnId, TurnPhase phase) {
        if (gameState.isFinished()) {
            return;
        }

        AdvanceTurnResponseType validation = validateUpgradeHouseRequest(row, col, playerId, turnId, phase);
        if (validation != AdvanceTurnResponseType.OK) {
            log.error("queued upgrade house command rejected with result {}", validation);
            return;
        }

        // check if user has enough resources
        Player player = this.gameState.getPlayers().get(playerId);
        if(!player.hasResources(Shop.UPGRADE_PRICE)){
            log.error("player {} has not enough resources", playerId);
            return;
        }

        ResourceBank resourceBank = this.boardService.resourceBank;
        resourceBank.giveResources(Shop.UPGRADE_PRICE);
        player.dropResources(Shop.UPGRADE_PRICE);

        boardService.upgradeHouse(row, col, playerId);
        boardService.publishResources(player);
        publishBankInternal();
        checkGameFinished();
        publishScoreboards();
    }

    private void buildRoadIfValid(int row, int col, String playerId, int turnId, TurnPhase phase) {
        if (gameState.isFinished()) {
            return;
        }

        AdvanceTurnResponseType validation = validateBuildRoadRequest(row, col, playerId, turnId, phase);
        if (validation != AdvanceTurnResponseType.OK) {
            log.error("queued build road command rejected with result {}", validation);
            return;
        }

        if (this.getCurrentPhase()==TurnPhase.ROAD_ACTION){
            boardService.buildRoad(row, col, playerId);
            triggerLongestRoadAchievementIfRoadBuilt(playerId, row, col);
            checkGameFinished();
            publishScoreboards();
            return;
        }

        // check if user has enough resources
        Player player = this.gameState.getPlayers().get(playerId);
        if(!player.hasResources(Shop.ROAD_PRICE)){
            log.error("player {} has not enough resources", playerId);
            return;
        }

        ResourceBank resourceBank = this.boardService.resourceBank;
        resourceBank.giveResources(Shop.ROAD_PRICE);
        player.dropResources(Shop.ROAD_PRICE);

        boardService.buildRoad(row, col, playerId);
        triggerLongestRoadAchievementIfRoadBuilt(playerId, row, col);
        boardService.publishResources(player);
        publishBankInternal();
        checkGameFinished();
        publishScoreboards();
    }

    private void triggerLongestRoadAchievementIfHouseBuilt(String playerId, int row, int col) {
        if (!playerOwnsHouseAt(playerId, row, col)) {
            return;
        }

        triggerLongestRoadAchievement(playerId, LongestRoadTriggerType.HOUSE_BUILT, row, col);
    }

    private void triggerLongestRoadAchievementIfRoadBuilt(String playerId, int row, int col) {
        if (!playerOwnsRoadAt(playerId, row, col)) {
            return;
        }

        triggerLongestRoadAchievement(playerId, LongestRoadTriggerType.ROAD_BUILT, row, col);
    }

    private boolean playerOwnsHouseAt(String playerId, int row, int col) {
        if (this.boardService.getBoard() == null) {
            return false;
        }

        Vertex vertex = this.boardService.getBoard().getVertexAt(row, col);
        if (vertex == null) {
            return false;
        }

        House house = vertex.getHouse();
        return house != null
            && house.getOwner() != null
            && playerId.equals(house.getOwner().getId());
    }

    private boolean playerOwnsRoadAt(String playerId, int row, int col) {
        if (this.boardService.getBoard() == null) {
            return false;
        }

        Edge edge = this.boardService.getBoard().getEdgeAt(row, col);
        if (edge == null) {
            return false;
        }

        Road road = edge.getRoad();
        return road != null
            && road.getOwner() != null
            && playerId.equals(road.getOwner().getId());
    }

    private void triggerLongestRoadAchievement(
        String playerId,
        LongestRoadTriggerType triggerType,
        int row,
        int col
    ) {
        Achievement achievement = this.achievements.get(AchievementType.LONGEST_ROAD);
        if (achievement == null) {
            return;
        }

        achievement.acheive(new LongestRoadAchievement.LongestRoadData(
            getGameContext(),
            playerId,
            triggerType,
            row,
            col
        ));
    }

    public synchronized AdvanceTurnResponseType submitExchangeBank(
            Map<Resource, Integer> offering,
            Map<Resource, Integer> requesting,
            String playerId,
            int turnId,
            TurnPhase phase) {
      AdvanceTurnResponseType preflight = validateExchangeRequest(playerId, turnId, phase);
      if (preflight != AdvanceTurnResponseType.OK) {
        return preflight;
      }
      commandQueue.offer(() -> exchangeBankIfValid(offering, requesting, playerId, turnId, phase));
      return AdvanceTurnResponseType.OK;
    }

    public synchronized AdvanceTurnResponseType submitExchangePort(
            Map<Resource, Integer> offering,
            Map<Resource, Integer> requesting,
            String playerId,
            int turnId,
            TurnPhase phase) {
      AdvanceTurnResponseType preflight = validateExchangeRequest(playerId, turnId, phase);
      if (preflight != AdvanceTurnResponseType.OK) {
        return preflight;
      }
      commandQueue.offer(() -> exchangePortIfValid(offering, requesting, playerId, turnId, phase));
      return AdvanceTurnResponseType.OK;
    }

    public synchronized AdvanceTurnResponseType submitExchangePlayer(
            Map<Resource, Integer> offering,
            Map<Resource, Integer> requesting,
            String playerId,
            int turnId,
            TurnPhase phase) {
      AdvanceTurnResponseType preflight = validateExchangeRequest(playerId, turnId, phase);
      if (preflight != AdvanceTurnResponseType.OK) {
        return preflight;
      }
      commandQueue.offer(() -> exchangePlayerIfValid(offering, requesting, playerId, turnId, phase));
      return AdvanceTurnResponseType.OK;
    }

    public synchronized AdvanceTurnResponseType exchangePlayerAccept(String offerId, String playerId, int turnId, TurnPhase phase) {
      AdvanceTurnResponseType preflight = validateExchangePhase(turnId, phase);
      if (preflight != AdvanceTurnResponseType.OK) {
        return preflight;
      }
      commandQueue.offer(() -> exchangePlayerAcceptIfValid(offerId, playerId, turnId, phase));
      return AdvanceTurnResponseType.OK;
    }

    public synchronized AdvanceTurnResponseType exchangePlayerDecline(String offerId, String playerId, int turnId, TurnPhase phase) {
      AdvanceTurnResponseType preflight = validateExchangePhase(turnId, phase);
      if (preflight != AdvanceTurnResponseType.OK) {
        return preflight;
      }
      commandQueue.offer(() -> exchangePlayerDeclineIfValid(offerId, playerId, turnId, phase));
      return AdvanceTurnResponseType.OK;
    }

    public synchronized AdvanceTurnResponseType exchangePlayerConfirm(String offerId, String playerId, String acceptingPlayerId, int turnId, TurnPhase phase) {
      AdvanceTurnResponseType preflight = validateExchangeRequest(playerId, turnId, phase);
      if (preflight != AdvanceTurnResponseType.OK) {
        return preflight;
      }
      commandQueue.offer(() -> exchangePlayerConfirmIfValid(offerId, playerId, acceptingPlayerId, turnId, phase));
      return AdvanceTurnResponseType.OK;
    }

    public synchronized AdvanceTurnResponseType exchangePlayerCancel(String offerId, String playerId, int turnId, TurnPhase phase) {
      AdvanceTurnResponseType preflight = validateExchangeRequest(playerId, turnId, phase);
      if (preflight != AdvanceTurnResponseType.OK) {
        return preflight;
      }
      commandQueue.offer(() -> exchangePlayerCancelIfValid(offerId, playerId, turnId, phase));
      return AdvanceTurnResponseType.OK;
    }

    private AdvanceTurnResponseType validateExchangeRequest(String playerId, int turnId, TurnPhase phase) {
      AdvanceTurnResponseType validation = validateCurrentPlayerTurnAndPhase(playerId, turnId, phase);
      if (validation != AdvanceTurnResponseType.OK) {
        return validation;
      }
      return validateExchangePhase(turnId, phase);
    }

    private AdvanceTurnResponseType validateExchangePhase(int turnId, TurnPhase phase) {
      AdvanceTurnResponseType validation = validateCurrentTurnAndPhase(turnId, phase);
      if (validation != AdvanceTurnResponseType.OK) {
        return validation;
      }
      if (phase != TurnPhase.PLAYER_ACTION) {
        log.error("exchange violated phase rule: requestedPhase={}, allowedPhase={}", phase, TurnPhase.PLAYER_ACTION);
        return AdvanceTurnResponseType.PHASE_MISMATCH;
      }
      return AdvanceTurnResponseType.OK;
    }

    private void exchangeBankIfValid(Map<Resource, Integer> offering, Map<Resource, Integer> requesting, String playerId, int turnId, TurnPhase phase) {
      if (validateExchangeRequest(playerId, turnId, phase) != AdvanceTurnResponseType.OK) {
        return;
      }
      boardService.exchangeBank(offering, requesting, playerId);
    }

    private void exchangePortIfValid(Map<Resource, Integer> offering, Map<Resource, Integer> requesting, String playerId, int turnId, TurnPhase phase) {
      if (validateExchangeRequest(playerId, turnId, phase) != AdvanceTurnResponseType.OK) {
        return;
      }
      boardService.exchangePort(offering, requesting, playerId);
    }

    private void exchangePlayerIfValid(Map<Resource, Integer> offering, Map<Resource, Integer> requesting, String playerId, int turnId, TurnPhase phase) {
      if (validateExchangeRequest(playerId, turnId, phase) != AdvanceTurnResponseType.OK) {
        return;
      }
      boardService.exchangePlayer(offering, requesting, playerId);
    }

    private void exchangePlayerAcceptIfValid(String offerId, String playerId, int turnId, TurnPhase phase) {
      if (validateExchangePhase(turnId, phase) != AdvanceTurnResponseType.OK) {
        return;
      }
      boardService.exchangePlayerAccept(offerId, playerId);
    }

    private void exchangePlayerDeclineIfValid(String offerId, String playerId, int turnId, TurnPhase phase) {
      if (validateExchangePhase(turnId, phase) != AdvanceTurnResponseType.OK) {
        return;
      }
      boardService.exchangePlayerDecline(offerId, playerId);
    }

    private void exchangePlayerConfirmIfValid(String offerId, String playerId, String acceptingPlayerId, int turnId, TurnPhase phase) {
      if (validateExchangeRequest(playerId, turnId, phase) != AdvanceTurnResponseType.OK) {
        return;
      }
      boardService.exchangePlayerConfirm(offerId, playerId, acceptingPlayerId);
    }

    private void exchangePlayerCancelIfValid(String offerId, String playerId, int turnId, TurnPhase phase) {
      if (validateExchangeRequest(playerId, turnId, phase) != AdvanceTurnResponseType.OK) {
        return;
      }
      boardService.exchangePlayerCancel(offerId, playerId);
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

    private int getTotalPoints(Player player) {
        return player.getPoint() + player.getVictoryPoints();
    }

    private List<String> getPlayerAchievements(Player player) {
        List<String> playerAchievements = new ArrayList<>();
        if (player.isHasLongesRoad()) {
            playerAchievements.add("Longest Road");
        }
        if (player.isHasLargestArmy()) {
            playerAchievements.add("Largest Army");
        }
        return playerAchievements;
    }

    private PlayerGameStats toPlayerGameStats(Player player, boolean revealVictoryPoints) {
        String color = player.getColor() == null ? null : player.getColor().name();
        int victoryPoints = revealVictoryPoints ? player.getVictoryPoints() : 0;
        return new PlayerGameStats(
            player.getId(),
            player.getName(),
            color,
            player.getPoint(),
            victoryPoints,
            player.getPoint() + victoryPoints,
            player.isHasLongesRoad(),
            player.isHasLargestArmy(),
            player.getUnusedBoughtDevCardCount(),
            player.getKnightsUsed(),
            player.getLongestRoad(),
            player.getId().equals(this.gameState.getCurrentPlayerId()),
            getPlayerAchievements(player)
        );
    }

    private PlayerFinishStats toFinishedPlayer(Player player) {
        String color = player.getColor() == null ? null : player.getColor().name();
        return new PlayerFinishStats(
            player.getId(),
            player.getName(),
            color,
            player.getPoint(),
            player.getVictoryPoints(),
            getTotalPoints(player),
            player.isHasLongesRoad(),
            player.isHasLargestArmy()
        );
    }

    public List<PlayerFinishStats> getPlayerFinishStats() {
        return this.gameState.getPlayers().values().stream()
            .map(this::toFinishedPlayer)
            .sorted(Comparator
                .comparingInt((PlayerFinishStats stats) -> stats.getTotalPoints())
                .thenComparingInt(stats -> stats.getVisiblePoints())
                .reversed())
            .toList();
    }

    public synchronized void publishScoreboard(String playerId) {
        GameCommand command = () -> publishScoreboardInternal(playerId);
        if (!gameLoopOn() || Thread.currentThread() == gameLoopThread) {
            executeCommand(command);
        } else {
            commandQueue.offer(command);
        }
    }

    private void publishScoreboardInternal(String playerId) {
        if (playerId == null || !this.gameState.getPlayers().containsKey(playerId)) {
            return;
        }

        List<PlayerGameStats> stats = this.gameState.getPlayerOrder().stream()
            .map(this.gameState.getPlayers()::get)
            .filter(player -> player != null)
            .map(player -> toPlayerGameStats(player, playerId.equals(player.getId())))
            .toList();

        this.simpMessagingTemplate.convertAndSend(SCOREBOARD_TOPIC_PREFIX + playerId, stats);
    }

    private void publishScoreboards() {
        for (String playerId : this.gameState.getPlayers().keySet()) {
            publishScoreboardInternal(playerId);
        }
    }

    private GameFinishedResponse buildGameFinishedResponse() {
        return new GameFinishedResponse(
            "ok",
            this.gameState.getCurrentPlayerId(),
            this.gameState.getTurnId(),
            this.gameState.getCurrentPhase()
        );
    }

    private boolean checkGameFinished() {
        if (this.gameState.isFinished()) {
            return true;
        }

        Optional<Player> winner = this.gameState.getPlayers().values().stream()
            .filter(player -> getTotalPoints(player) >= 10)
            .max(Comparator
                .comparingInt(this::getTotalPoints));
                // .thenComparingInt(Player::getPoint));

        if (winner.isEmpty()) {
            return false;
        }

        Player winningPlayer = winner.get();
        this.gameState.setFinished(true);
        this.gameState.setStage(GameStage.FINISH);
        this.gameState.setWinnerPlayerId(winningPlayer.getId());
        this.gameState.setFinishedAtMs(System.currentTimeMillis());

        GameFinishedResponse response = buildGameFinishedResponse();
        publishScoreboards();
        publishPublicGameMessage(response);
        this.gameLogService.record(
            "GAME_FINISHED",
            winningPlayer.getName() + " won the game",
            winningPlayer.getId()
        );
        log.info("game finished: winner={}, totalPoints={}", winningPlayer.getName(), getTotalPoints(winningPlayer));
        this.shutdownService.scheduleShutdown(FINISH_SHUTDOWN_DELAY, "game finished");

        Thread loopThread = this.gameLoopThread;
        if (loopThread != null) {
            loopThread.interrupt();
        }

        return true;
    }

    public void shutdownGameProcess(String reason) {
        this.shutdownService.shutdownNow(reason);
    }


    public synchronized void submitSyncGame(String playerId) {
        if(!this.gameState.getPlayers().containsKey(playerId)){
            return;
        }

        GameCommand command = () -> syncGameInternal(playerId);
        if (!gameLoopOn() || Thread.currentThread() == gameLoopThread) {
            executeCommand(command);
        } else {
            commandQueue.offer(command);
        }
    }

    public void syncGameInternal(String playerId){
        Player player = this.gameState.getPlayers().get(playerId);
        if (player == null) {
            return;
        }

        if (this.gameState.isFinished()) {
            GameFinishedResponse response = buildGameFinishedResponse();
            response.setPublicEventSequence(this.gameState.getPublicEventSequence());
            this.simpMessagingTemplate.convertAndSend(
                "/topic/player/" + playerId + "/sync",
                response
            );
            return;
        }

        TurnState currentTurn = this.gameState.getCurrentTurn();
        TurnEvent.SyncData syncData = null;
        if (currentTurn != null) {
            List<TurnEvent> events = currentTurn.getTurnEvents();
            int currentEventIndex = currentTurn.getCurrentEventIndex();
            if (events != null && currentEventIndex >= 0 && currentEventIndex < events.size()) {
                syncData = events.get(currentEventIndex).getSyncData();
            }
        }

        GameSyncResponse response = new GameSyncResponse(
            "ok",
            EventType.GAME_SYNC,
            this.gameState.getCurrentPlayerId(),
            this.gameState.getTurnId(),
            this.gameState.getCurrentPhase(),
            syncData,
            this.gameState.getLastDiceRoll()
        );
        response.setPublicEventSequence(this.gameState.getPublicEventSequence());

        this.simpMessagingTemplate.convertAndSend(
            "/topic/player/" + playerId + "/sync",
            response
        );
        this.simpMessagingTemplate.convertAndSend(
            "/topic/player/" + playerId + "/resources",
            player.getResources()
        );
        publishDevCards(player);
        publishScoreboardInternal(playerId);
        publishBankInternal();
    }

    private void publishPublicGameMessage(GeneralResponse response) {
        response.setPublicEventSequence(this.gameState.nextPublicEventSequence());
        this.simpMessagingTemplate.convertAndSend("/topic/game", response);
    }

    public synchronized CompletableFuture<DevCardUseResult> submitUseDevCard(DevCard card, String playerId, int turnId, TurnPhase turnPhase) {
        DevCardUseResult preflight = validateDevCardUse(card, playerId, turnId, turnPhase);
        if (preflight != DevCardUseResult.OK) {
            return CompletableFuture.completedFuture(preflight);
        }

        return submitCommand(
            () -> validateAndUseDevCard(card, playerId, turnId, turnPhase),
            DevCardUseResult.PHASE_MISMATCH
        );
    }

    public synchronized CompletableFuture<AdvanceTurnResponseType> submitBuyDevCard(String playerId, int turnId, TurnPhase turnPhase) {
        AdvanceTurnResponseType preflight = validateBuyDevCard(playerId, turnId, turnPhase);
        if (preflight != AdvanceTurnResponseType.OK) {
            return CompletableFuture.completedFuture(preflight);
        }

        return submitCommand(
            () -> buyDevCardInternal(playerId, turnId, turnPhase),
            AdvanceTurnResponseType.PHASE_MISMATCH
        );
    }

    private AdvanceTurnResponseType validateBuyDevCard(String playerId, int turnId, TurnPhase turnPhase) {
        AdvanceTurnResponseType validation = validateCurrentPlayerTurnAndPhase(playerId, turnId, turnPhase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }
        if (turnPhase != TurnPhase.PLAYER_ACTION) {
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }
        Player player = this.gameState.getPlayers().get(playerId);
        if (player == null) {
            return AdvanceTurnResponseType.INTERNAL_ERROR;
        }
        return AdvanceTurnResponseType.OK;
    }

    private AdvanceTurnResponseType buyDevCardInternal(String playerId, int turnId, TurnPhase turnPhase) {
        if (gameState.isFinished()) {
            return AdvanceTurnResponseType.PHASE_MISMATCH;
        }

        AdvanceTurnResponseType validation = validateBuyDevCard(playerId, turnId, turnPhase);
        if (validation != AdvanceTurnResponseType.OK) {
            return validation;
        }

        Player player = this.gameState.getPlayers().get(playerId);
        if(!player.hasResources(Shop.DEVCARD_PRICE)){
            log.error("player has no resoures for buying DevCard!!!");
            return AdvanceTurnResponseType.INTERNAL_ERROR;
        }

        if(!this.devCardBank.hasCards()){
            log.error("DevBank is empty!!!");
            return AdvanceTurnResponseType.INTERNAL_ERROR;
        }

        ResourceBank resourceBank = this.boardService.resourceBank;
        resourceBank.giveResources(Shop.DEVCARD_PRICE);
        player.dropResources(Shop.DEVCARD_PRICE);

        DevCard card = this.devCardBank.get();
        if (card == null) {
            // this with 99.999999... probability will never run
            return AdvanceTurnResponseType.INTERNAL_ERROR;
        }
        if (card == DevCard.VICTORY_POINT) {
            player.giveDevCard(card, 1, this.gameState.getTurnId(), true);
            DevHandler handler = this.devCardOrginizer.getHandler(card);
            if (handler == null) {
                log.error("cannot use bought victory point card because no handler exists");
                return AdvanceTurnResponseType.INTERNAL_ERROR;
            }
            handler.handleDev(this.getGameContext());
        } else {
            player.giveDevCard(card, 1, this.gameState.getTurnId());
        }

        boardService.publishResources(player);
        publishDevCards(player);
        publishBankInternal();
        gameLogService.record("DEV_CARD_BOUGHT", player.getName() + " bought a development card", playerId);
        checkGameFinished();
        publishScoreboards();
        return AdvanceTurnResponseType.OK;
    }

    private DevCardUseResult validateDevCardUse(DevCard card, String playerId, int turnId, TurnPhase turnPhase) {
        if (card == DevCard.VICTORY_POINT) {
            return DevCardUseResult.CARD_NOT_SUPPORTED;
        }

        AdvanceTurnResponseType validation = validateCurrentPlayerTurnAndPhase(playerId, turnId, turnPhase);
        if (validation == AdvanceTurnResponseType.NOT_YOUR_TURN) {
            return DevCardUseResult.NOT_YOUR_TURN;
        }
        if (validation == AdvanceTurnResponseType.TURN_ID_MISMATCH) {
            return DevCardUseResult.TURN_ID_MISMATCH;
        }
        if (validation == AdvanceTurnResponseType.PHASE_MISMATCH) {
            return DevCardUseResult.PHASE_MISMATCH;
        }

        Player player = this.gameState.getPlayers().get(playerId);
        if (player == null) {
            log.error("dev card use violated player-card rule: unknownPlayerId={}, card={}", playerId, card);
            return DevCardUseResult.CARD_NOT_OWNED;
        }

        int currentTurnId = this.gameState.getTurnId();
        if (player.hasUsedDevCardOnTurn(currentTurnId)) {
            log.error("dev card use violated one-card-per-turn rule: playerId={}, turnId={}", playerId, currentTurnId);
            return DevCardUseResult.CARD_ALREADY_USED_THIS_TURN;
        }

        Optional<OwnedDevCard> ownedCard = player.getPlayableDevCard(card, currentTurnId);
        if (ownedCard.isEmpty()) {
            if (player.hasDevCardBoughtThisTurn(card, currentTurnId)) {
                log.error("dev card use violated bought-this-turn rule: playerId={}, card={}, turnId={}", playerId, card, currentTurnId);
                return DevCardUseResult.CARD_BOUGHT_THIS_TURN;
            }
            log.error("dev card use violated ownership rule: playerId={}, card={}", playerId, card);
            return DevCardUseResult.CARD_NOT_OWNED;
        }

        DevHandler handler = this.devCardOrginizer.getHandler(card);
        if (handler == null) {
            log.error("dev card use violated handler rule: unsupportedCard={}", card);
            return DevCardUseResult.CARD_NOT_SUPPORTED;
        }

        return DevCardUseResult.OK;
    }

    private DevCardUseResult validateAndUseDevCard(DevCard card, String playerId, int turnId, TurnPhase turnPhase) {
        DevCardUseResult validation = validateDevCardUse(card, playerId, turnId, turnPhase);
        if (validation != DevCardUseResult.OK) {
            return validation;
        }

        return useDevCardInternal(card, playerId, turnId, turnPhase);
    }

    private DevCardUseResult useDevCardInternal(DevCard card,String playerId, int turnId,TurnPhase turnPhase){
        if (card == DevCard.VICTORY_POINT) {
            return DevCardUseResult.CARD_NOT_SUPPORTED;
        }

        if(!this.getCurrentPlayerId().equals(playerId)){
            log.error(
                "cannot use dev card because it is not player's turn: requestedPlayerId={}, currentPlayerId={}",
                playerId,
                this.getCurrentPlayerId()
            );
            return DevCardUseResult.NOT_YOUR_TURN;
        }

        if (turnId != this.gameState.getTurnId()) {
            log.error(
                "cannot use dev card due to turn-id mismatch: requestedTurnId={}, currentTurnId={}",
                turnId,
                this.gameState.getTurnId()
            );
            return DevCardUseResult.TURN_ID_MISMATCH;
        }
        if (turnPhase != this.gameState.getCurrentPhase()) {
            log.error(
                "cannot use dev card due to phase mismatch: requestedPhase={}, currentPhase={}",
                turnPhase,
                this.gameState.getCurrentPhase()
            );
            return DevCardUseResult.PHASE_MISMATCH;
        }

        Player player = this.gameState.getPlayers().get(playerId);
        if (player == null) {
            log.error("cannot use dev card because player is missing: playerId={}, card={}", playerId, card);
            return DevCardUseResult.CARD_NOT_OWNED;
        }

        int currentTurnId = this.gameState.getTurnId();
        if (player.hasUsedDevCardOnTurn(currentTurnId)) {
            log.error("cannot use dev card because player already used one this turn: playerId={}, turnId={}", playerId, currentTurnId);
            return DevCardUseResult.CARD_ALREADY_USED_THIS_TURN;
        }

        Optional<OwnedDevCard> ownedCard = player.getPlayableDevCard(card, currentTurnId);
        if (ownedCard.isEmpty()) {
            if (player.hasDevCardBoughtThisTurn(card, currentTurnId)) {
                log.error("cannot use dev card bought this turn: playerId={}, card={}, turnId={}", playerId, card, currentTurnId);
                return DevCardUseResult.CARD_BOUGHT_THIS_TURN;
            }
            log.error("cannot use dev card because player does not own it: playerId={}, card={}", playerId, card);
            return DevCardUseResult.CARD_NOT_OWNED;
        }

        DevHandler handler = this.devCardOrginizer.getHandler(card);
        if (handler == null) {
            log.error("cannot use dev card because no handler exists: card={}", card);
            return DevCardUseResult.CARD_NOT_SUPPORTED;
        }

        handler.handleDev(this.getGameContext());
        player.removeDevCard(ownedCard.get());
        player.markDevCardUsedOnTurn(currentTurnId);
        publishDevCards(player);
        checkGameFinished();
        publishScoreboards();
        log.info("player {} dev cards after use: {}", playerId, player.getDevCards());
        return DevCardUseResult.OK;
    }

    public synchronized void giveDevCardToPlayer(String playerId, DevCard card) {
        Player player = this.gameState.getPlayers().get(playerId);
        if (player == null) {
            return;
        }
        player.giveDevCard(card, 1, this.gameState.getTurnId());
        publishDevCards(player);
        publishScoreboards();
    }

    public void publishPlayerDevCards(String playerId) {
        GameCommand command = () -> publishPlayerDevCardsInternal(playerId);
        if (!gameLoopOn() || Thread.currentThread() == gameLoopThread) {
            executeCommand(command);
        } else {
            commandQueue.offer(command);
        }
    }

    private void publishPlayerDevCardsInternal(String playerId) {
        Player player = this.gameState.getPlayers().get(playerId);
        if (player == null) {
            return;
        }

        publishDevCards(player);
    }

    public synchronized void publishBuildingBank(String playerId) {
        GameCommand command = () -> publishBuildingBankInternal(playerId);
        if (!gameLoopOn() || Thread.currentThread() == gameLoopThread) {
            executeCommand(command);
        } else {
            commandQueue.offer(command);
        }
    }

    private void publishBuildingBankInternal(String playerId) {
        Player player = this.gameState.getPlayers().get(playerId);
        if (player == null) {
            return;
        }

        boardService.publishBuildingBank(player);
    }

    private void publishDevCards(Player player) {
        this.simpMessagingTemplate.convertAndSend(
            "/topic/player/" + player.getId() + "/devcards",
            player.getDevCards()
        );
    }

    public synchronized void publishBank() {
        GameCommand command = () -> publishBankInternal();
        if (!gameLoopOn() || Thread.currentThread() == gameLoopThread) {
            executeCommand(command);
        } else {
            commandQueue.offer(command);
        }
    }

    private void publishBankInternal() {
        this.simpMessagingTemplate.convertAndSend(
            "/game/bank",
            new BankStateResponse(boardService.getResourceBankSnapshot(), this.devCardBank.size())
        );
    }

}
