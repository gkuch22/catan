package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class TimerMessage extends GeneralResponse {
    private long duration;
    private long startPoint;

    public TimerMessage(
        String status,
        String currentPlayerId,
        int currentTurnId,
        EventType eventType,
        TurnPhase turnPhase,
        long duration,
        long startTime
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId, turnPhase);
        this.duration = duration;
        this.startPoint = startTime;
    }
}