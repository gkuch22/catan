package com.catanteam.catan.model.game_models.messages.requests;

import com.catanteam.catan.model.game_models.TurnModels.TurnEventType;

import lombok.Data;

@Data
public class NextEventRequest {
    private String playerId;
    private int version;
    private TurnEventType eventType;
}