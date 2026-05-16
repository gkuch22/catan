package com.catanteam.catan.controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;

import com.catanteam.catan.model.game_models.messages.requests.NextEventRequest;
import com.catanteam.catan.model.game_models.messages.requests.GameReadyRequest;
import com.catanteam.catan.service.GameService;
import com.catanteam.catan.service.LobbyService;
import com.catanteam.catan.model.game_models.messages.responses.AdvanceTurnResponse ;
import com.catanteam.catan.model.game_models.AdvanceTurnResponseType;

@RestController
public class GameController {
    private final GameService gameService;
    private final LobbyService lobbyService;
    private final SimpMessagingTemplate simpMessagingTemplate;

    public GameController(GameService gameService, LobbyService lobbyService ,SimpMessagingTemplate simpMessagingTemplate) {
        this.gameService = gameService;
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.lobbyService = lobbyService;
    }

    private void sendPrivateMessage(String sessionId, Object payload) {
        SimpMessageHeaderAccessor sendHa = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        sendHa.setSessionId(sessionId);
        sendHa.setLeaveMutable(true);
        this.simpMessagingTemplate.convertAndSendToUser(sessionId, "/queue/game", payload, sendHa.getMessageHeaders());
    }

    @MessageMapping("/game.nextEvent")
    public synchronized void nextEvent(NextEventRequest request, SimpMessageHeaderAccessor headerAccessor) {
        System.out.println("Force-ending current event, requested by: " + request.getPlayerId());

    
        AdvanceTurnResponseType res = this.gameService.endCurrentEvent(request.getPlayerId(), request.getTurnId(),request.getEventType());
        if(res != AdvanceTurnResponseType.OK) {
            AdvanceTurnResponse response = new AdvanceTurnResponse(
                res.getValue(),
                this.gameService.getCurrentPlayerId(),
                this.gameService.getTurnId(),
                this.gameService.getCurrentPhase()
            );
            String user = headerAccessor.getSessionId();
            this.sendPrivateMessage(user, response);
        }
    }

    @MessageMapping("/game.ready")
    public void gameReady(GameReadyRequest request) {
        if (request == null) {
            return;
        }

        if(!lobbyService.isGameStarted() || gameService.gameLoopOn()){
            return;
        }

        boolean shouldStart = this.gameService.markPlayerReadyAndShouldStart(request.getPlayerId());
        if (shouldStart) {
            this.gameService.startGameLoop();
        }
    }
}