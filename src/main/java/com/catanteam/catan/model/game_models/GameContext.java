package com.catanteam.catan.model.game_models;

import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.service.BoardService;

import lombok.Data;

import java.util.concurrent.BlockingQueue;

@Data
public class GameContext {
    private final GameState gameState;
    private final SimpMessagingTemplate messagingTemplate;
    private final BlockingQueue<Long> eventCompletionQueue;
    private final BoardService boardService;
    private TurnEvent turnEvent;

    public GameContext(
            GameState gameState,
            SimpMessagingTemplate messagingTemplate,
            BlockingQueue<Long> eventCompletionQueue,
            BoardService boardService
        ) {
        this.gameState = gameState;
        this.messagingTemplate = messagingTemplate;
        this.eventCompletionQueue = eventCompletionQueue;
        this.boardService = boardService;
    }

    public GameState getGameState() {
        return gameState;
    }

    public SimpMessagingTemplate getMessagingTemplate() {
        return messagingTemplate;
    }

    public void signalEventComplete() {
        eventCompletionQueue.offer(Long.valueOf(gameState.getTurnId()));
    }
}
