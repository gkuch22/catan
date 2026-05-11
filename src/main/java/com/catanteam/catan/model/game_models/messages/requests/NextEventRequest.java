package com.catanteam.catan.model.game_models.messages.requests;

import lombok.Data;

@Data
public class NextEventRequest {
    private String playerId;
    private int version;
}