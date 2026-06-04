package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.DiceAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.DropCardsAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.KnightMoveRobberAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.KnightTakeResourceAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.service.BoardService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class DiceActionTest {

  @Test
  void rollingSevenInsertsDistinctRobberEventsAfterDiceEvent() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);
    gameState.incTurnId();
    BoardService boardService = mock(BoardService.class);
    GameContext ctx = new GameContext(gameState, mock(SimpMessagingTemplate.class), boardService, null, mock(GameCommandSink.class));
    DiceAction diceAction = new FixedDiceAction(3, 4);
    List<TurnEvent> turnEvents = new ArrayList<>(List.of(
        new TurnEvent(30_000L, List.of(diceAction), ctx),
        new TurnEvent(100_000L, List.of(new PlayAction()), newChildContext(ctx))
    ));
    gameState.setCurrentTurn(new TurnState(turnEvents));

    diceAction.onComplete(ctx, EventCompletionReason.FORCE_END, null);

    assertEquals(5, turnEvents.size());
    assertInstanceOf(DropCardsAction.class, turnEvents.get(1).getCurrAction());
    assertInstanceOf(KnightMoveRobberAction.class, turnEvents.get(2).getCurrAction());
    assertInstanceOf(KnightTakeResourceAction.class, turnEvents.get(3).getCurrAction());
    assertInstanceOf(PlayAction.class, turnEvents.get(4).getCurrAction());
    verify(boardService, never()).distributeResources(7);
  }

  private static GameContext newChildContext(GameContext ctx) {
    return new GameContext(
        ctx.getGameState(),
        ctx.getMessagingTemplate(),
        ctx.getBoardService(),
        ctx.getAchievemnts(),
        ctx.getCommandSink()
    );
  }

  private static class FixedDiceAction extends DiceAction {
    private final List<Integer> rolls;
    private int index = 0;

    private FixedDiceAction(int firstDie, int secondDie) {
      this.rolls = List.of(firstDie, secondDie);
    }

    @Override
    protected int rollDice() {
      return rolls.get(index++);
    }
  }
}
