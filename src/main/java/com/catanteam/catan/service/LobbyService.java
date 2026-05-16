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
        boolean playerExist = pendingPlayers.values().stream().anyMatch(p -> p.getName().toLowerCase().equals(playerName.toLowerCase()));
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
        boolean playerExist = pendingPlayers.containsKey(playerId);
        if (!playerExist) {
            throw new IllegalArgumentException("Such player did not join!!!");
        }   
        PlayerLobbyState player = pendingPlayers.get(playerId);
        players.put(playerId, player);
        
        return player;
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

    public String[] getCurrentPlayerIds() {
        return players.keySet().toArray(new String[0]);
    }

}
