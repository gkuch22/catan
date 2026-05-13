package com.catanteam.catan.controller;

import com.catanteam.catan.service.GameService;
import com.catanteam.catan.service.LobbyService;
import com.catanteam.catan.model.LobbyModels.LobbyEventType;
import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.requests.GeneralMessage;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.requests.JoinMessage;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.responses.JoinResponse;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.responses.PageOpenResponse;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.responses.LeaveResponse;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.responses.ReadyResponse;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.responses.GameStartedResponse;

import java.util.Set;

import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.SimpSession;
import org.springframework.messaging.simp.user.SimpUser;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

@Controller
public class LobbyController {
    private final LobbyService lobbyService;
    private final GameService gameService;
    private final SimpMessagingTemplate simpMessagingTemplate;
    private final SimpUserRegistry simpUserRegistry;

    public LobbyController(
        LobbyService lobbyService,
        GameService gameService,
        SimpMessagingTemplate simpMessagingTemplate,
        SimpUserRegistry simpUserRegistry
    ) {
        this.lobbyService = lobbyService;
        this.gameService = gameService;
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.simpUserRegistry = simpUserRegistry;
    }

    // @GetMapping("/lobby")
    // public String lobby(){
    //     System.out.println("Received message in lobby controller");
    //     // DOTO: 
    //     // if lobby.gameStarted redirect to game page
    //     // else return lobby page
    //     return "ok";
    // }

    @MessageMapping("/lobby.ack")
    @SendTo("/topic/lobby")
    public JoinResponse ack(JoinMessage message, SimpMessageHeaderAccessor headerAccessor) {
        System.out.println("Attempting to ack player: " + message.getPlayerName() + message.getPlayerId());
        
        try{
            PlayerLobbyState newPlayer = lobbyService.ackPlayer(message.getPlayerId(),message.getPlayerName());
            JoinResponse res = JoinResponse.getAck("success", newPlayer.getId(), newPlayer.getName(), false);
            return res;
        } catch (IllegalArgumentException e) {
            JoinResponse res = new JoinResponse(e.getMessage());
            res.setType(LobbyEventType.ACK.getValue());
            return res;
        }
    
    }
    

    @MessageMapping("/lobby.join")
    public void join(JoinMessage message, SimpMessageHeaderAccessor headerAccessor) {
        System.out.println("Received join request from player: " + message.getPlayerName());
        String senderSessionId = headerAccessor.getSessionId();
        try {
            PlayerLobbyState newPlayer = lobbyService.addPlayer(message.getPlayerName());

            JoinResponse senderResponse = JoinResponse.getJoin("success", newPlayer.getId(), newPlayer.getName(), true);

            if (senderSessionId != null) {
                simpMessagingTemplate.convertAndSendToUser(
                    senderSessionId,
                    "/queue/lobby",
                    senderResponse,
                    createHeaders(senderSessionId)
                );
            }
        } catch (IllegalArgumentException e) {
            System.err.println("Error joining lobby: " + e.getMessage());
            if (senderSessionId != null) {
                simpMessagingTemplate.convertAndSendToUser(
                    senderSessionId,
                    "/queue/lobby",
                    new JoinResponse(e.getMessage()),
                    createHeaders(senderSessionId)
                );
            }
        }
    }

    private MessageHeaders createHeaders(String sessionId) {
        SimpMessageHeaderAccessor headerAccessor = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        headerAccessor.setSessionId(sessionId);
        headerAccessor.setLeaveMutable(true);
        return headerAccessor.getMessageHeaders();
    }

    // send only to the player who opened the page
    @MessageMapping("/lobby.opened")
    @SendToUser("/queue/lobby")
    public PageOpenResponse opened(GeneralMessage message) {
        System.out.println("Received lobby opened event from player: " + message.getPlayerId());
        PlayerLobbyState player = lobbyService.getPlayerById(message.getPlayerId());
        PlayerLobbyState[] players = lobbyService.getPlayers();
        return new PageOpenResponse("success", players, player);
    }

    @MessageMapping("/lobby.ready")
    @SendTo("/topic/lobby")
    public ReadyResponse ready(GeneralMessage message) {
        PlayerLobbyState player = lobbyService.getPlayerById(message.getPlayerId());
        if (player != null) {
            player.setReady(!player.isReady());
        }
        return new ReadyResponse("ok", message.getPlayerId());
    }

    @MessageMapping("/lobby.leave")
    @SendTo("/topic/lobby")
    public LeaveResponse leave(GeneralMessage message) {
        System.out.println("Received leave request from player: " + message.getPlayerId());
        boolean removed = lobbyService.removePlayerById(message.getPlayerId());
        if (removed) {
            return new LeaveResponse("ok", message.getPlayerId());
        } else {
            return new LeaveResponse("error");
        }
    }
    @MessageMapping("/lobby.start")
    @SendTo("/topic/lobby")
    public synchronized GameStartedResponse start(GeneralMessage message) {
        if (lobbyService.isGameStarted()) {
            // Do not send message if game already started
            return null;
        }

        // check if message.playerId is the real player
        PlayerLobbyState player = lobbyService.getPlayerById(message.getPlayerId());
        if (player == null) {
            return new GameStartedResponse("error");
        }

        this.gameService.copyPlayersToGameState(lobbyService.getPlayers());
        this.gameService.resetGameStartReadiness();
        lobbyService.setGameStarted(true);
        return new GameStartedResponse("ok", lobbyService.getCurrentPlayerIds(), this.gameService.getTurnId(), this.gameService.getCurrentPlayerId());
    }
}
