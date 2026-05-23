package com.catanteam.catan.service;

import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class LobbyService {
    private Map<String, PlayerLobbyState> players = new ConcurrentHashMap<>();
    private Map<String, PlayerLobbyState> pendingPlayers = new ConcurrentHashMap<>();
    private boolean gameStarted = false;

    public synchronized PlayerLobbyState addPlayer(String playerName) throws IllegalArgumentException {
        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException("Player name cannot be empty.");
        }

        boolean playerExist = hasPlayerWithName(playerName);
        if (playerExist) {
            // Handle duplicate player name case (e.g., throw an exception or return an error response)
            throw new IllegalArgumentException("Player name already exists in the lobby.");
        }   

        // generate player id
        String playerId = java.util.UUID.randomUUID().toString();
        PlayerLobbyState newPlayer = new PlayerLobbyState(playerId, playerName, false);
        pendingPlayers.put(playerId, newPlayer);
        return newPlayer;
    }

    public synchronized PlayerLobbyState ackPlayer(String playerId, String playerName) throws IllegalArgumentException {
        PlayerLobbyState player = pendingPlayers.get(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Such player did not join!!!");
        }   

        if (playerName == null || !player.getName().equals(playerName)) {
            throw new IllegalArgumentException("Player ack does not match pending player.");
        }

        pendingPlayers.remove(playerId);
        players.put(playerId, player);
        
        return player;
    }

    public synchronized boolean toggleReady(String playerId) {
        PlayerLobbyState player = players.get(playerId);
        if (player == null) {
            return false;
        }
        player.setReady(!player.isReady());
        return true;
    }

    public synchronized PlayerLobbyState[] getPlayers() {
        return players.values().toArray(new PlayerLobbyState[0]);
    }

    public synchronized PlayerLobbyState getPlayerById(String playerId) {
        return players.get(playerId);
    }

    public synchronized boolean removePlayerById(String playerId) {
        pendingPlayers.remove(playerId);
        return players.remove(playerId) != null;
    }

    public synchronized boolean isGameStarted() {
        return gameStarted;
    }

    public synchronized void setGameStarted(boolean gameStarted) {
        this.gameStarted = gameStarted;
    }

    public synchronized String[] getCurrentPlayerIds() {
        return players.keySet().toArray(new String[0]);
    }

    private boolean hasPlayerWithName(String playerName) {
        return pendingPlayers.values().stream()
            .anyMatch(p -> p.getName().equalsIgnoreCase(playerName))
            || players.values().stream()
            .anyMatch(p -> p.getName().equalsIgnoreCase(playerName));
    }

}
