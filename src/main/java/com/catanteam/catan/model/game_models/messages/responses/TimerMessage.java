package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.game_models.GameEventType;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class TimerMessage extends GeneralResponse {
    private TimerEventType eventType;
    private long duration;
    private long startPoint;

    public TimerMessage(
        String status,
        String currentPlayerId,
        int currentTurnId,
        TimerEventType eventType,
        long duration,
        long startTime
    ) {
        super(status, GameEventType.EVENT_HAPPENED.getValue(), currentPlayerId, currentTurnId);
        this.eventType = eventType;
        this.duration = duration;
        this.startPoint = startTime;
    }
}