package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.devcards.handlers.VictoryPointHandler;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VictoryPointHandlerTest {

  @Test
  void incrementsCurrentPlayersPoints() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);

    GameContext ctx = new GameContext(gameState, null, null, null, null);

    int pointsBefore = player.getVictoryPoints();
    new VictoryPointHandler().handleDev(ctx);

    assertEquals(pointsBefore + 1, player.getVictoryPoints());
  }
}
