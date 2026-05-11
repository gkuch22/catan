package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.HandlerFunctions;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import java.util.Map;
import java.util.HashMap;

import com.catanteam.catan.controller.GameController;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimerPayload;
import java.util.function.Consumer;

public abstract class GeneralHandler<T> {
    protected final SimpMessagingTemplate simpMessagingTemplate;
    protected final GameService gameService;
    protected final GameController gameController;

    public GeneralHandler(
        SimpMessagingTemplate simpMessagingTemplate,
        GameService gameService,
        GameController gameController
    ) {
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.gameService = gameService;
        this.gameController = gameController;
    }

    public abstract void handleStart(T payload);

    public abstract void handleEnd(T payload);
}