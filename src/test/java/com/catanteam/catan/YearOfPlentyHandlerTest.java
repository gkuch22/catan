package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.YearOfPlentyAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.devcards.handlers.YearOfPlentyHandler;
import com.catanteam.catan.service.BoardService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class YearOfPlentyHandlerTest {

  @Test
  void insertsYearOfPlentyActionIntoCurrentEvent() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);

    SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    BoardService boardService = mock(BoardService.class);
    GameCommandSink commandSink = mock(GameCommandSink.class);
    GameContext ctx = new GameContext(gameState, messagingTemplate, boardService, null, commandSink);
    TurnEvent turnEvent = new TurnEvent(5_000L, List.of(new PlayAction()), ctx);
    gameState.setCurrentTurn(new TurnState(List.of(turnEvent)));

    new YearOfPlentyHandler().handleDev(ctx);

    assertInstanceOf(YearOfPlentyAction.class, turnEvent.getCurrAction());
    assertEquals(15_000L, turnEvent.getDuration());
  }

  @Test
  void selectedResourcesAreTakenFromBankForCurrentPlayer() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);

    BoardService boardService = mock(BoardService.class);
    List<Resource> resources = List.of(Resource.WOOD, Resource.WOOD);
    when(boardService.canTakeResourcesFromBank(resources)).thenReturn(true);

    YearOfPlentyAction action = new YearOfPlentyAction();
    GameContext ctx = new GameContext(gameState, mock(SimpMessagingTemplate.class), boardService, null, mock(GameCommandSink.class));
    GameStep step = new GameStep(TurnPhase.YEAR_OF_PLENTY_ACTION, new YearOfPlentyAction.YearOfPlentyMetaData(resources));

    action.validateAction(ctx, step);
    action.onComplete(ctx, EventCompletionReason.FORCE_END, step.getMetaData());

    verify(boardService).takeResourcesFromBankForPlayer(eq("p1"), eq(resources));
  }

  @Test
  void naturalEndRandomlyTakesTwoResourcesFromBank() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);

    BoardService boardService = mock(BoardService.class);
    YearOfPlentyAction action = new YearOfPlentyAction();
    GameContext ctx = new GameContext(gameState, mock(SimpMessagingTemplate.class), boardService, null, mock(GameCommandSink.class));

    action.onComplete(ctx, EventCompletionReason.NATURAL_END, null);

    verify(boardService).takeRandomResourcesFromBankForPlayer("p1", 2);
  }
}
