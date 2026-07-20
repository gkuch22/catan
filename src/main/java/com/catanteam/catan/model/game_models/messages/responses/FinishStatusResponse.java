package com.catanteam.catan.model.game_models.messages.responses;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class FinishStatusResponse {
    private String status;
    private long serverTime;
    private long finishedAtMs;
    private long shutdownAtMs;
}
