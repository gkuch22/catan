package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Board;
import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.board_models.Edge;
import com.catanteam.catan.model.board_models.Road;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement.LongestRoadData;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement.LongestRoadTriggerType;
import com.catanteam.catan.service.BoardService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;

class LongestRoadAchievementTest {

  @Test
  void recomputingTieBeforeOwnerDoesNotReadConcurrentMapWithNullKey() {
    Player firstPlayer = new Player("Player 1", "p1", Color.RED);
    Player secondPlayer = new Player("Player 2", "p2", Color.BLUE);
    GameContext ctx = contextWith(firstPlayer, secondPlayer);
    Board board = ctx.getBoardService().getBoard();
    LongestRoadAchievement achievement = new LongestRoadAchievement();

    setRoads(board, firstPlayer, new int[][] {{0, 0}, {1, 0}, {2, 0}, {3, 0}});
    setRoads(board, secondPlayer, new int[][] {{0, 2}, {1, 1}, {2, 2}, {3, 1}});

    assertDoesNotThrow(() -> achievement.acheive(new LongestRoadData(
        ctx,
        "p1",
        LongestRoadTriggerType.HOUSE_BUILT,
        0,
        0
    )));

    assertFalse(firstPlayer.isHasLongesRoad());
    assertFalse(secondPlayer.isHasLongesRoad());
    assertEquals(0, firstPlayer.getPoint());
    assertEquals(0, secondPlayer.getPoint());
  }

  private static void setRoads(Board board, Player player, int[][] locations) {
    for (int[] location : locations) {
      Edge edge = board.getEdgeAt(location[0], location[1]);
      edge.setRoad(new Road(edge.getRow(), edge.getCol(), player));
    }
  }

  private static GameContext contextWith(Player... players) {
    Map<String, Player> playersById = new ConcurrentHashMap<>();
    for (Player player : players) {
      playersById.put(player.getId(), player);
    }
    GameState gameState = new GameState(playersById, List.copyOf(playersById.keySet()));
    BoardService boardService = new BoardService(mock(SimpMessagingTemplate.class), gameState);
    boardService.initBoard();

    return new GameContext(
        gameState,
        mock(SimpMessagingTemplate.class),
        boardService,
        null,
        mock(GameCommandSink.class)
    );
  }
}
