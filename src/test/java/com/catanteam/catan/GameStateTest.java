package com.catanteam.catan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;

class GameStateTest {

  @Test
  void currentColorComesFromCurrentPlayer() {
    Player player = new Player("Player 1", "p1", Color.YELLOW);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));

    assertEquals("YELLOW", gameState.getCurrentColor());
  }

  @Test
  void currentColorDoesNotFallbackToIndexColorWhenPlayerIsMissing() {
    GameState gameState = new GameState(Map.of(), List.of("missing-player"));

    assertNull(gameState.getCurrentColor());
  }
}
