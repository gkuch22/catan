package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class StartTimerPayload {
    private TurnPhase turnPhase;
    private long startTime;
    private long duration;

    public StartTimerPayload(int duration) {
        this.startTime = System.currentTimeMillis();
        this.duration = duration;
    }

    public StartTimerPayload(long startTime, int duration) {
        this.startTime = startTime;
        this.duration = duration;
    }

}