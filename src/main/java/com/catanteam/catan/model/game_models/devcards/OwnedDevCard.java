package com.catanteam.catan.model.game_models.devcards;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class OwnedDevCard {
    private DevCard type;
    private int boughtTurnId;

    public boolean wasBoughtOnTurn(int turnId) {
        return this.boughtTurnId == turnId;
    }

    public boolean canBePlayedOnTurn(int currentTurnId) {
        return this.boughtTurnId < currentTurnId;
    }
}
