package com.catanteam.catan.service;

import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.messages.responses.GameLogEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class GameLogService {
    public static final String LOG_TOPIC = "/topic/game/log";
    public static final String PLAYER_LOGS_TOPIC_PREFIX = "/topic/player/";
    public static final String PLAYER_LOGS_TOPIC_SUFFIX = "/logs";
    private static final int MAX_ENTRIES = 50;

    private final SimpMessagingTemplate messagingTemplate;
    private final GameState gameState;
    private final List<GameLogEntry> entries = new ArrayList<>();
    private final AtomicLong nextSequence = new AtomicLong(0);

    public synchronized void clear() {
        entries.clear();
        nextSequence.set(0);
    }

    public GameLogEntry record(String type, String message) {
        return record(type, message, null);
    }

    public synchronized GameLogEntry record(String type, String message, String playerId) {
        Player player = null;
        if (playerId != null && gameState != null && gameState.getPlayers() != null) {
            player = gameState.getPlayers().get(playerId);
        }
        long sequence = nextSequence.incrementAndGet();
        GameLogEntry entry = new GameLogEntry(
            sequence,
            Long.toString(sequence),
            type,
            message,
            System.currentTimeMillis(),
            gameState == null ? 0 : gameState.getTurnId(),
            player == null ? playerId : player.getId(),
            player == null ? null : player.getName(),
            player == null || player.getColor() == null ? null : player.getColor().name()
        );

        entries.add(entry);
        while (entries.size() > MAX_ENTRIES) {
            entries.removeFirst();
        }
        publishSafely(LOG_TOPIC, entry);
        return entry;
    }

    public synchronized List<GameLogEntry> history() {
        return List.copyOf(entries);
    }

    public void publishHistory(String playerId) {
        if (playerId == null || playerId.isBlank()) {
            return;
        }

        publishSafely(PLAYER_LOGS_TOPIC_PREFIX + playerId + PLAYER_LOGS_TOPIC_SUFFIX, history());
    }

    public String playerName(String playerId) {
        if (gameState == null || gameState.getPlayers() == null) {
            return "Unknown player";
        }
        Player player = gameState.getPlayers().get(playerId);
        return player == null ? "Unknown player" : player.getName();
    }

    private void publishSafely(String destination, Object payload) {
        if (messagingTemplate == null) {
            return;
        }

        try {
            messagingTemplate.convertAndSend(destination, payload);
        } catch (RuntimeException e) {
            log.warn("failed to publish game log to {}", destination, e);
        }
    }
}
