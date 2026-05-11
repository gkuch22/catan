package com.catanteam.catan.model.game_models;
import lombok.Data;

import java.util.List;
import java.util.Map;

import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GameState {
    private Map<String, Player> players;
    private List<String> playerOrder;
    private int currentPlayerIndex;
    private int version;
    private TurnState currentTurn;

    public GameState(Map<String, Player> players, List<String> playerOrder) {
        this.players = players;
        this.playerOrder = playerOrder;
        this.currentPlayerIndex = 0;
        this.version = 1;
    }
}