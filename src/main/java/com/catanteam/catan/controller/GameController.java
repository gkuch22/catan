package com.catanteam.catan.controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;

import com.catanteam.catan.model.game_models.messages.requests.NextEventRequest;
import com.catanteam.catan.model.game_models.messages.requests.GameReadyRequest;
import com.catanteam.catan.service.GameService;
import com.catanteam.catan.service.GameLogService;
import com.catanteam.catan.service.LobbyService;
import com.catanteam.catan.model.game_models.messages.responses.AdvanceTurnResponse ;
import com.catanteam.catan.model.game_models.AdvanceTurnResponseType;
import com.catanteam.catan.model.game_models.devcards.DevCardUseResult;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.DropCardsAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.MonopolyAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.YearOfPlentyAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.KnightMoveRobberAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.KnightTakeResourceAction;
import com.catanteam.catan.model.game_models.messages.requests.BuyDevCardRequest;
import com.catanteam.catan.model.game_models.messages.requests.DropCardsRequest;
import com.catanteam.catan.model.game_models.messages.requests.KnightMoveRobberRequest;
import com.catanteam.catan.model.game_models.messages.requests.KnightTakeResourceRequest;
import com.catanteam.catan.model.game_models.messages.requests.MonopolyResourceRequest;
import com.catanteam.catan.model.game_models.messages.requests.UseDevCardRequest;
import com.catanteam.catan.model.game_models.messages.requests.YearOfPlentyResourceRequest;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.GeneralResponse;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
public class GameController {
    private final GameService gameService;
    private final GameLogService gameLogService;
    private final LobbyService lobbyService;
    private final SimpMessagingTemplate simpMessagingTemplate;

    public GameController(GameService gameService, GameLogService gameLogService, LobbyService lobbyService ,SimpMessagingTemplate simpMessagingTemplate) {
        this.gameService = gameService;
        this.gameLogService = gameLogService;
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.lobbyService = lobbyService;
    }

    private void sendPrivateMessage(String sessionId, Object payload) {
        SimpMessageHeaderAccessor sendHa = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        sendHa.setSessionId(sessionId);
        sendHa.setLeaveMutable(true);
        this.simpMessagingTemplate.convertAndSendToUser(sessionId, "/queue/game", payload, sendHa.getMessageHeaders());
    }

    private AdvanceTurnResponse currentTurnResponse(String status) {
        return new AdvanceTurnResponse(
            status,
            this.gameService.getCurrentPlayerId(),
            this.gameService.getTurnId(),
            this.gameService.getCurrentColor(),
            this.gameService.getCurrentPhase()
        );
    }

    private boolean isTurnDelay(AdvanceTurnResponseType result) {
        return result == AdvanceTurnResponseType.TURN_ID_MISMATCH
            || result == AdvanceTurnResponseType.PHASE_MISMATCH;
    }

    private boolean isTurnDelay(DevCardUseResult result) {
        return result == DevCardUseResult.TURN_ID_MISMATCH
            || result == DevCardUseResult.PHASE_MISMATCH;
    }

    private void sendTurnDelayIfNeeded(String sessionId, AdvanceTurnResponseType result) {
        log.info("advance turn request completed with result {}", result);
        if (isTurnDelay(result)) {
            this.sendPrivateMessage(sessionId, currentTurnResponse(result.getValue()));
        }
    }

    private void sendTurnDelayIfNeeded(String sessionId, DevCardUseResult result) {
        log.info("dev card/action request completed with result {}", result);
        if (isTurnDelay(result)) {
            this.sendPrivateMessage(sessionId, currentTurnResponse(result.name()));
        }
    }

    @MessageMapping("/game.nextEvent")
    public synchronized void nextEvent(NextEventRequest request, SimpMessageHeaderAccessor headerAccessor) {
        log.info("force-ending current event requested by player {}", request.getPlayerId());

        String user = headerAccessor.getSessionId();
        this.gameService
            .submitEndCurrentEvent(request.getPlayerId(), request.getTurnId(),request.getTurnPhase())
            .thenAccept(res -> {
                sendTurnDelayIfNeeded(user, res);
            });
    }

    @MessageMapping("/game.ready")
    public synchronized void gameReady(GameReadyRequest request) {
        if (request == null) {
            log.error("game ready violated request rule: request is null");
            return;
        }

        if(!lobbyService.isGameStarted() || gameService.gameLoopOn()){
            log.error(
                "game ready violated start rule: lobbyGameStarted={}, gameLoopOn={}, playerId={}",
                lobbyService.isGameStarted(),
                gameService.gameLoopOn(),
                request.getPlayerId()
            );
            return;
        }

        this.gameService.markPlayerReadyAndStartIfNeeded(request.getPlayerId());
    }

    @MessageMapping("/game.useDevCard")
    public synchronized void useDevCard(UseDevCardRequest req, SimpMessageHeaderAccessor headerAccessor){
        String user = headerAccessor.getSessionId();
        this.gameService
            .submitUseDevCard(req.getDevCard(), req.getPlayerId(), req.getTurnId(), req.getTurnPhase())
            .thenAccept(result -> {
                log.info("use dev card request {} -> {}", req, result);
                sendTurnDelayIfNeeded(user, result);
            });
    }

    @MessageMapping("/game.buyDevCard")
    public synchronized void buyDevCard(BuyDevCardRequest req, SimpMessageHeaderAccessor headerAccessor){
        String user = headerAccessor.getSessionId();
        this.gameService
            .submitBuyDevCard(req.getPlayerId(), req.getTurnId(), req.getTurnPhase())
            .thenAccept(result -> {
                log.info("buy dev card request {} -> {}", req, result);
                if (result == AdvanceTurnResponseType.OK) {
                    this.sendPrivateMessage(user, new GeneralResponse(
                        "COMPLETE",
                        EventType.DEV_CARD_BOUGHT.name(),
                        this.gameService.getCurrentPlayerId(),
                        this.gameService.getTurnId(),
                        this.gameService.getCurrentPhase()
                    ));
                    return;
                }
                sendTurnDelayIfNeeded(user, result);
            });
    }

    @MessageMapping("/game.devcard.monopoly")
    public synchronized void monopolyResource(MonopolyResourceRequest req, SimpMessageHeaderAccessor headerAccessor){
        String user = headerAccessor.getSessionId();
        this.gameService
            .submitCurrentAction(
                req.getPlayerId(),
                req.getTurnId(),
                req.getTurnPhase(),
                new MonopolyAction.MonopolyMetaData(req.getResource())
            )
            .thenAccept(result -> {
                log.info("monopoly resource request {} -> {}", req, result);
                sendTurnDelayIfNeeded(user, result);
            });
    }

    @MessageMapping("/game.devcard.yearofplenty")
    public synchronized void yearOfPlentyResources(YearOfPlentyResourceRequest req, SimpMessageHeaderAccessor headerAccessor){
        String user = headerAccessor.getSessionId();
        this.gameService
            .submitCurrentAction(
                req.getPlayerId(),
                req.getTurnId(),
                req.getTurnPhase(),
                new YearOfPlentyAction.YearOfPlentyMetaData(req.getResources())
            )
            .thenAccept(result -> {
                log.info("year of plenty resources request {} -> {}", req, result);
                sendTurnDelayIfNeeded(user, result);
            });
    }

    @MessageMapping("/game.dropCards")
    public synchronized void dropCards(DropCardsRequest req, SimpMessageHeaderAccessor headerAccessor){
        String user = headerAccessor.getSessionId();
        this.gameService
            .submitDropCards(
                req.getPlayerId(),
                req.getTurnId(),
                req.getTurnPhase(),
                new DropCardsAction.DropCardsMetaData(req.getPlayerId(),req.getResources())
            )
            .thenAccept(result -> {
                log.info("drop cards request {} -> {}", req, result);
                sendTurnDelayIfNeeded(user, result);
            });
    }

    @MessageMapping("/game.devcard.knight.moveRobber")
    public synchronized void knightMoveRobber(KnightMoveRobberRequest req, SimpMessageHeaderAccessor headerAccessor){
        String user = headerAccessor.getSessionId();
        log.info("knight action end {} {}",req.getTurnPhase(),this.gameService.getCurrentPhase());
        this.gameService
            .submitCurrentAction(
                req.getPlayerId(),
                req.getTurnId(),
                req.getTurnPhase(),
                new KnightMoveRobberAction.KnightMoveRobberMetaData(req.getRow(), req.getCol())
            )
            .thenAccept(result -> {
                log.info("knight move robber request {} -> {}", req, result);
                sendTurnDelayIfNeeded(user, result);
            });
    }

    @MessageMapping("/game.devcard.knight.takeResource")
    public synchronized void knightTakeResource(KnightTakeResourceRequest req, SimpMessageHeaderAccessor headerAccessor){
        String user = headerAccessor.getSessionId();
        this.gameService
            .submitCurrentAction(
                req.getPlayerId(),
                req.getTurnId(),
                req.getTurnPhase(),
                new KnightTakeResourceAction.KnightTakeResourceMetaData(req.getTargetPlayerId())
            )
            .thenAccept(result -> {
                log.info("knight take resource request {} -> {}", req, result);
                sendTurnDelayIfNeeded(user, result);
            });
    }

    @MessageMapping("/game.devcards")
    public synchronized void devCards(GameReadyRequest req){
        if (req == null) {
            return;
        }
        log.info("publishing dev cards for player {}", req.getPlayerId());
        this.gameService.publishPlayerDevCards(req.getPlayerId());
    }

    @MessageMapping("/game.scoreboard")
    public synchronized void scoreboard(GameReadyRequest req){
        if (req == null || req.getPlayerId() == null) {
            return;
        }
        log.info("publishing scoreboard for player {}", req.getPlayerId());
        this.gameService.publishScoreboard(req.getPlayerId());
    }

    @MessageMapping("/game.bank")
    public synchronized void bank(GameReadyRequest req){
        if (req == null || req.getPlayerId() == null) {
            return;
        }
        log.info("publishing bank for player {}", req.getPlayerId());
        this.gameService.publishBank();
    }

    @MessageMapping("/game.buildingbank")
    public synchronized void buildingBank(GameReadyRequest req){
        if (req == null || req.getPlayerId() == null) {
            return;
        }
        log.info("publishing building bank for player {}", req.getPlayerId());
        this.gameService.publishBuildingBank(req.getPlayerId());
    }

    @MessageMapping("/game.logs")
    public synchronized void logs(GameReadyRequest req){
        if (req == null || req.getPlayerId() == null) {
            return;
        }
        log.info("publishing logs for player {}", req.getPlayerId());
        this.gameLogService.publishHistory(req.getPlayerId());
    }

    @MessageMapping("/game.sync")
    public synchronized void syncGame(GameReadyRequest req){
        if (req == null || req.getPlayerId() == null) {
            return;
        }
        log.info("SYNC message for player {}", req.getPlayerId());

        this.gameService.submitSyncGame(req.getPlayerId());
    }

}
