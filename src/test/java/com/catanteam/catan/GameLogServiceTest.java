package com.catanteam.catan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.messages.responses.GameLogEntry;
import com.catanteam.catan.service.GameLogService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class GameLogServiceTest {

  @Test
  void assignsMonotonicSequencesAndReturnsHistoryInOrder() {
    Player player = new Player("Alice", "p1", Color.RED);
    GameState gameState = new GameState(Map.of(player.getId(), player), List.of(player.getId()));
    SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    GameLogService logService = new GameLogService(messagingTemplate, gameState);

    GameLogEntry first = logService.record("TURN_ADVANCED", "Alice's turn started", player.getId());
    GameLogEntry second = logService.record("ROAD_BUILT", "Alice built a road", player.getId());

    assertEquals(1, first.getSequence());
    assertEquals(2, second.getSequence());
    assertEquals(List.of(first, second), logService.history());
    verify(messagingTemplate, times(1)).convertAndSend(eq(GameLogService.LOG_TOPIC), eq(first));
    verify(messagingTemplate, times(1)).convertAndSend(eq(GameLogService.LOG_TOPIC), eq(second));
  }

  @Test
  void keepsOnlyLatestTwoHundredEntries() {
    GameState gameState = new GameState();
    GameLogService logService = new GameLogService(mock(SimpMessagingTemplate.class), gameState);

    for (int i = 0; i < 205; i++) {
      logService.record("TEST", "entry " + i);
    }

    List<GameLogEntry> history = logService.history();
    assertEquals(200, history.size());
    assertEquals(6, history.getFirst().getSequence());
    assertEquals(205, history.getLast().getSequence());
  }

  @Test
  void clearDropsHistoryAndResetsSequence() {
    GameLogService logService = new GameLogService(mock(SimpMessagingTemplate.class), new GameState());
    logService.record("TEST", "before clear");

    logService.clear();
    GameLogEntry entry = logService.record("TEST", "after clear");

    assertEquals(1, entry.getSequence());
    assertEquals(List.of(entry), logService.history());
  }
}
