package com.catanteam.catan.model.game_models.messages.responses;
import lombok.Data;
import lombok.EqualsAndHashCode;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventType;


@Data
@EqualsAndHashCode(callSuper = true)
public class StartTimerResponse extends EventResponse{
    private long duration;
    private long startPoint;

    public StartTimerResponse(
        String status,
        String nextPlayerId,
        int newTurnId,
        long duration,
        long startPoint,
        TurnPhase turnPhase
    ) {
        super(status,nextPlayerId,newTurnId,EventType.TIMER_STARTED,turnPhase);
        this.duration = duration;
        this.startPoint = startPoint;
    }
}