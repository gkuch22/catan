package com.catanteam.catan.model.LobbyModels;

import com.catanteam.catan.model.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


public class LobbyState {
    private Map<String, Player> players = new ConcurrentHashMap<>();
    // private boolean gameStarted = false;

    public Player addPlayer(String playerId, String playerName) throws IllegalArgumentException {
        boolean playerExist = players.values().stream().anyMatch(p -> p.getName().toLowerCase().equals(playerName.toLowerCase()));
        if (playerExist) {
            // Handle duplicate player name case (e.g., throw an exception or return an error response)
            throw new IllegalArgumentException("Player name already exists in the lobby.");
        }   

        // generate player id
        Player newPlayer = new Player(playerId, playerName, false);
        players.put(playerId, newPlayer);
        return newPlayer;
    }

    public Player[] getPlayers() {
        return players.values().toArray(new Player[0]);
    }

    public Player getPlayerById(String playerId) {
        return players.get(playerId);
    }

    public boolean removePlayerById(String playerId) {
        return players.remove(playerId) != null;
    }

}
