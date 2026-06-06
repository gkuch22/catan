package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.achievements.AchievementData;
import com.catanteam.catan.model.game_models.achievements.LargestArmyAchievement;
import com.catanteam.catan.service.BoardService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class LargestArmyAchievementTest {

  @Test
  void awardsLargestArmyAfterThreeKnights() {
    Player player = new Player("Player 1", "p1", Color.RED);
    useKnights(player, 3);
    LargestArmyAchievement achievement = new LargestArmyAchievement();

    achievement.acheive(new AchievementData(contextWith(player), "p1"));

    assertTrue(player.isHasLargestArmy());
    assertEquals(2, player.getPoint());
  }

  @Test
  void transfersLargestArmyOnlyWhenAnotherPlayerExceedsCurrentLargest() {
    Player firstPlayer = new Player("Player 1", "p1", Color.RED);
    Player secondPlayer = new Player("Player 2", "p2", Color.BLUE);
    GameContext ctx = contextWith(firstPlayer, secondPlayer);
    LargestArmyAchievement achievement = new LargestArmyAchievement();

    useKnights(firstPlayer, 3);
    achievement.acheive(new AchievementData(ctx, "p1"));

    useKnights(secondPlayer, 3);
    achievement.acheive(new AchievementData(ctx, "p2"));

    assertTrue(firstPlayer.isHasLargestArmy());
    assertFalse(secondPlayer.isHasLargestArmy());
    assertEquals(2, firstPlayer.getPoint());
    assertEquals(0, secondPlayer.getPoint());

    secondPlayer.incKnightsUsed();
    achievement.acheive(new AchievementData(ctx, "p2"));

    assertFalse(firstPlayer.isHasLargestArmy());
    assertTrue(secondPlayer.isHasLargestArmy());
    assertEquals(0, firstPlayer.getPoint());
    assertEquals(2, secondPlayer.getPoint());
  }

  private static void useKnights(Player player, int count) {
    for (int i = 0; i < count; i++) {
      player.incKnightsUsed();
    }
  }

  private static GameContext contextWith(Player... players) {
    Map<String, Player> playersById = new ConcurrentHashMap<>();
    for (Player player : players) {
      playersById.put(player.getId(), player);
    }

    return new GameContext(
        new GameState(playersById, List.copyOf(playersById.keySet())),
        mock(SimpMessagingTemplate.class),
        mock(BoardService.class),
        null,
        mock(GameCommandSink.class)
    );
  }
}
