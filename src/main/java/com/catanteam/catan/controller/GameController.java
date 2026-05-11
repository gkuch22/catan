package com.catanteam.catan.controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;

import com.catanteam.catan.model.game_models.messages.requests.FinishTurnRequest;
import com.catanteam.catan.model.game_models.messages.requests.NextEventRequest;
import com.catanteam.catan.service.GameService;
import com.catanteam.catan.model.game_models.messages.responses.FinishTurnResponse;
import com.catanteam.catan.model.game_models.FinishTurnResponseType;

@RestController
public class GameController {
    private final GameService gameService;
    private final SimpMessagingTemplate simpMessagingTemplate;

    public GameController(GameService gameService, SimpMessagingTemplate simpMessagingTemplate) {
        this.gameService = gameService;
        this.simpMessagingTemplate = simpMessagingTemplate;
    }

    private void sendPrivateMessage(String sessionId, Object payload) {
        SimpMessageHeaderAccessor sendHa = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        sendHa.setSessionId(sessionId);
        sendHa.setLeaveMutable(true);
        this.simpMessagingTemplate.convertAndSendToUser(sessionId, "/queue/game", payload, sendHa.getMessageHeaders());
    }

    @MessageMapping("/game.nextEvent")
    public void nextEvent(NextEventRequest request, SimpMessageHeaderAccessor headerAccessor) {
        System.out.println("Force-ending current event, requested by: " + request.getPlayerId());

        
        this.gameService.endCurrentEvent();
    }

    @MessageMapping("/game.finishTurn")
    public synchronized void finish(FinishTurnRequest request, SimpMessageHeaderAccessor headerAccessor) {
        FinishTurnResponseType res = this.gameService.finishTurn(request.getPlayerId(), request.getVersion());
        
        if(res != FinishTurnResponseType.OK) {
            FinishTurnResponse response = new FinishTurnResponse(res.getValue(), this.gameService.getCurrentPlayerId(), this.gameService.getVersion());
            String user = headerAccessor.getSessionId();
            this.sendPrivateMessage(user, response);
            return;
        }
        System.out.println("Turn finished: " + this.gameService.getCurrentPlayerId() + ", version: " + this.gameService.getVersion());
        FinishTurnResponse response = new FinishTurnResponse("ok", this.gameService.getCurrentPlayerId(), this.gameService.getVersion());
        this.simpMessagingTemplate.convertAndSend("/topic/game", response);
    }
}