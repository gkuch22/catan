package com.catanteam.catan.controller;

import java.util.List;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.web.bind.annotation.RestController;
import java.security.Principal;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.MessageHeaders;

import com.catanteam.catan.model.game_models.messages.requests.FinishTurnRequest;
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

    @MessageMapping("/game.finishTurn")
    public synchronized FinishTurnResponse finish(FinishTurnRequest request, Principal principal, SimpMessageHeaderAccessor headerAccessor) {
        FinishTurnResponseType res = this.gameService.finishTurn(request.getPlayerId(), request.getVersion());
        if (res == FinishTurnResponseType.VERSION_MISMATCH) {
            FinishTurnResponse response = new FinishTurnResponse("version_mismatch", null, this.gameService.getVersion());
            String user;
            MessageHeaders sendHeaders = null;
            user = headerAccessor.getSessionId();
            this.sendPrivateMessage(user, response);
            return null;
        }

        if (res == FinishTurnResponseType.NOT_YOUR_TURN) {
            return null;
        }

        // OK -> broadcast to all subscribers
        System.out.println("Turned finished: " + this.gameService.getCurrentPlayerId() + ", version: " + this.gameService.getVersion());
        FinishTurnResponse response = new FinishTurnResponse("ok", this.gameService.getCurrentPlayerId(), this.gameService.getVersion());
        this.simpMessagingTemplate.convertAndSend("/topic/game", response);
        return null; // response is sent via messaging template, so we return null here
    }
}