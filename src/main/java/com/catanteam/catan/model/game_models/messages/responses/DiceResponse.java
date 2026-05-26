package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DiceResponse extends GeneralResponse {
    private int firstDie;
    private int secondDie;
    private int total;
    private String playerColor;

    public DiceResponse(
        String status,
        String currentPlayerId,
        int currentTurnId,
        EventType eventType,
        int firstDie,
        int secondDie,
        String playerColor
    ) {
        super(status, eventType.name(), currentPlayerId, currentTurnId,TurnPhase.DICE_ACTION);
        this.firstDie = firstDie;
        this.secondDie = secondDie;
        this.total = firstDie + secondDie;
        this.playerColor = playerColor;
    }
}
