package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import lombok.Data;
import lombok.AllArgsConstructor;

@Data
public class StartTimerPayload {
    private long startTime;
    private int duration;

    public StartTimerPayload(int duration) {
        this.startTime = System.currentTimeMillis();
        this.duration = duration;
    }

    public StartTimerPayload(long startTime, int duration) {
        this.startTime = startTime;
        this.duration = duration;
    }

}