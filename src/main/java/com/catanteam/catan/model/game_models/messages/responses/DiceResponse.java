package com.catanteam.catan.model.game_models.messages.responses;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DiceResponse extends GeneralResponse {
    private int firstDie;
    private int secondDie;
    private int total;

    public DiceResponse(
        String status,
        String currentPlayerId,
        int currentTurnId,
        EventType eventType,
        int firstDie,
        int secondDie
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId);
        this.firstDie = firstDie;
        this.secondDie = secondDie;
        this.total = firstDie + secondDie;
    }
}