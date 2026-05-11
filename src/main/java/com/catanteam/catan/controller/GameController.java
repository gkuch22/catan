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
import com.catanteam.catan.model.game_models.messages.requests.NextEventRequest;
import com.catanteam.catan.service.GameService;
import com.catanteam.catan.model.game_models.messages.responses.FinishTurnResponse;
import com.catanteam.catan.model.game_models.FinishTurnResponseType;
import java.util.Map;
import java.util.HashMap;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimer;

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
        System.out.println("Received next event request from player: " + request.getPlayerId() + ", version: " + request.getVersion());
        // validation steps can be added here (e.g., check if playerId is valid, check if version matches current game state version, etc.)

        // end current event and start next one, broadcast changes
        this.gameService.endCurrentEvent();
        this.gameService.startCurrentEvent();
        // var event = this.gameService.getCurrentTurnEvent();
        // if (event != null) {
        //     Map<String, Object> payload = new HashMap<>();
        //     payload.put("type", event.getType().getValue());
        //     if (event instanceof StartTimer) {
        //         StartTimer st = (StartTimer) event;
        //         payload.put("duration", st.getDuration());
        //     }
        //     this.simpMessagingTemplate.convertAndSend("/topic/game", payload);
        // }
    }

    @MessageMapping("/game.finishTurn")
    public synchronized void finish(FinishTurnRequest request, SimpMessageHeaderAccessor headerAccessor) {
        FinishTurnResponseType res = this.gameService.finishTurn(request.getPlayerId(), request.getVersion());
        
        if(res != FinishTurnResponseType.OK) {
            FinishTurnResponse response = new FinishTurnResponse(res.getValue(), this.gameService.getCurrentPlayerId(), this.gameService.getVersion());
            String user = headerAccessor.getSessionId();
            MessageHeaders sendHeaders = null;
            this.sendPrivateMessage(user, response);
            return;
        }

        this.gameService.startTurn();
        // OK -> broadcast to all subscribers
        System.out.println("Turned finished: " + this.gameService.getCurrentPlayerId() + ", version: " + this.gameService.getVersion());
        FinishTurnResponse response = new FinishTurnResponse("ok", this.gameService.getCurrentPlayerId(), this.gameService.getVersion());
        this.simpMessagingTemplate.convertAndSend("/topic/game", response);
    }
}