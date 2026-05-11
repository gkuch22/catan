package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.HandlerFunctions;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import java.util.Map;
import java.util.HashMap;
import com.catanteam.catan.model.game_models.TurnModels.TurnModels.StartTimerPayload;
import java.util.function.Consumer;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.HandlerFunctions.GeneralHandler;

public class TimerHandler extends GeneralHandler<StartTimerPayload> {
    // Method matching Consumer<StartPayload> to be used as onStart

    public TimeHandler(){

    }


    @Override
    public void handleStart(StartTimerPayload payload) {
        System.out.println("Timer started with duration: " + payload.getDuration() + "ms");
        // this.simpMessagingTemplate.convertAndSend("/topic/game", msg);
    }

    @Override
    public void handleEnd(StartTimerPayload payload) {
        System.out.println("Timer ended");
        // Map<String, Object> msg = new HashMap<>();
        // this.simpMessagingTemplate.convertAndSend("/topic/game", msg);
    }
}