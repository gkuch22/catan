package com.catanteam.catan;

import com.catanteam.catan.model.LobbyEvent;
import com.catanteam.catan.model.LobbyMessage;
import com.catanteam.catan.model.Player;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Controller
public class LobbyController {

    // In-memory lobby state; keyed by player ID
    private final Map<String, Player> players = new ConcurrentHashMap<>();

    @MessageMapping("/lobby.join")
    @SendTo("/topic/lobby")
    public LobbyEvent join(LobbyMessage message) {
        players.put(message.getPlayerId(),
                new Player(message.getPlayerId(), message.getPlayerName(), false));
        return new LobbyEvent("PLAYER_LIST", playerList());
    }

    @MessageMapping("/lobby.opened")
    @SendTo("/topic/lobby")
    public LobbyEvent opened(LobbyMessage message) {
        return new LobbyEvent("PLAYER_LIST", playerList());
    }

    @MessageMapping("/lobby.ready")
    @SendTo("/topic/lobby")
    public LobbyEvent ready(LobbyMessage message) {
        Player player = players.get(message.getPlayerId());
        if (player != null) {
            player.setReady(message.isReady());
        }
        return new LobbyEvent("PLAYER_LIST", playerList());
    }

    @MessageMapping("/lobby.leave")
    @SendTo("/topic/lobby")
    public LobbyEvent leave(LobbyMessage message) {
        players.remove(message.getPlayerId());
        return new LobbyEvent("PLAYER_LIST", playerList());
    }

    @MessageMapping("/lobby.start")
    @SendTo("/topic/lobby")
    public LobbyEvent start(LobbyMessage message) {
        return new LobbyEvent("GAME_STARTED", playerList());
    }

    private List<Player> playerList() {
        return new ArrayList<>(players.values());
    }
}
