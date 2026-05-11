package com.catanteam.catan.model.game_models;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import java.util.concurrent.BlockingQueue;

public class GameContext {
    private final GameState gameState;
    private final SimpMessagingTemplate messagingTemplate;
    private final BlockingQueue<String> eventCompletionQueue;

    public GameContext(
            GameState gameState,
            SimpMessagingTemplate messagingTemplate,
            BlockingQueue<String> eventCompletionQueue) {
        this.gameState = gameState;
        this.messagingTemplate = messagingTemplate;
        this.eventCompletionQueue = eventCompletionQueue;
    }

    public GameState getGameState() {
        return gameState;
    }

    public SimpMessagingTemplate getMessagingTemplate() {
        return messagingTemplate;
    }

    public void signalEventComplete() {
        eventCompletionQueue.offer("DONE");
    }
}
