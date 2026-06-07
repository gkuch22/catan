package com.catanteam.catan.model.game_models;

import com.catanteam.catan.service.BoardService;
import com.catanteam.catan.service.GameLogService;

import java.util.Map;

import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.achievements.Achievement;
import com.catanteam.catan.model.game_models.achievements.AchievementType;
import com.catanteam.catan.model.game_models.messages.responses.GeneralResponse;

import lombok.Data;

@Data
public class GameContext {
    private final GameState gameState;
    private final SimpMessagingTemplate messagingTemplate;
    private final BoardService boardService;
    private final GameLogService gameLogService;
    private final GameCommandSink commandSink;
    private final Map<AchievementType,Achievement> achievemnts;
    private TurnEvent turnEvent;

    public GameContext(
            GameState gameState,
            SimpMessagingTemplate messagingTemplate,
            BoardService boardService,
            GameLogService gameLogService,
            Map<AchievementType,Achievement> achievemnts,
            GameCommandSink commandSink
        ) {
        this.gameState = gameState;
        this.messagingTemplate = messagingTemplate;
        this.boardService = boardService;
        this.gameLogService = gameLogService;
        this.commandSink = commandSink;
        this.achievemnts = achievemnts;
    }

    public GameContext(
            GameState gameState,
            SimpMessagingTemplate messagingTemplate,
            BoardService boardService,
            Map<AchievementType,Achievement> achievemnts,
            GameCommandSink commandSink
        ) {
        this(
            gameState,
            messagingTemplate,
            boardService,
            new GameLogService(messagingTemplate, gameState),
            achievemnts,
            commandSink
        );
    }

    public GameState getGameState() {
        return gameState;
    }

    public SimpMessagingTemplate getMessagingTemplate() {
        return messagingTemplate;
    }

    public void publishPublicEvent(String destination, GeneralResponse response) {
        if (response != null) {
            response.setPublicEventSequence(gameState.nextPublicEventSequence());
        }
        messagingTemplate.convertAndSend(destination, response);
    }

    public void signalEventTimeout(int turnId, int eventIndex) {
        commandSink.submitEventTimeout(turnId, eventIndex);
    }

    public void signalEventFinished(int turnId, int eventIndex) {
        commandSink.submitEventFinished(turnId, eventIndex);
    }
}
