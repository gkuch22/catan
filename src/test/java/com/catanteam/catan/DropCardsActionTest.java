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
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.DropCardsAction;
import com.catanteam.catan.service.BoardService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class DropCardsActionTest {

  @Test
  void selectedCardsAreDroppedForCurrentPlayerAndRandomCardsForOthers() {
    Player currentPlayer = new Player("Player 1", "p1", Color.RED);
    currentPlayer.setResources(emptyResources());
    currentPlayer.giveResource(Resource.WOOD, 8);
    Player otherPlayer = new Player("Player 2", "p2", Color.BLUE);
    otherPlayer.setResources(emptyResources());
    otherPlayer.giveResource(Resource.BRICK, 8);
    Player smallHandPlayer = new Player("Player 3", "p3", Color.GREEN);
    smallHandPlayer.setResources(emptyResources());
    smallHandPlayer.giveResource(Resource.SHEEP, 7);

    GameState gameState = new GameState(
        Map.of("p1", currentPlayer, "p2", otherPlayer, "p3", smallHandPlayer),
        List.of("p1", "p2", "p3")
    );
    gameState.setCurrentPlayerIndex(0);
    BoardService boardService = new BoardService(mock(SimpMessagingTemplate.class), gameState);
    DropCardsAction action = new DropCardsAction();
    GameContext ctx = new GameContext(gameState, mock(SimpMessagingTemplate.class), boardService, null, mock(GameCommandSink.class));
    List<Resource> selectedResources = List.of(Resource.WOOD, Resource.WOOD, Resource.WOOD, Resource.WOOD);
    action.onStart(ctx);
    assertFalse(action.validateAction(ctx, new GameStep(
        TurnPhase.DROP_CARDS_ACTION,
        new DropCardsAction.DropCardsMetaData("p1", selectedResources)
    )));
    assertEquals(4, currentPlayer.getResources().get(Resource.WOOD));

    action.onComplete(
        ctx,
        EventCompletionReason.FORCE_END,
        null
    );

    assertEquals(4, currentPlayer.getResources().get(Resource.WOOD));
    assertEquals(4, otherPlayer.getResources().get(Resource.BRICK));
    assertEquals(7, smallHandPlayer.getResources().get(Resource.SHEEP));
  }

  @Test
  void validateRequiresHalfOfCurrentPlayersCards() {
    Player player = new Player("Player 1", "p1", Color.RED);
    player.setResources(emptyResources());
    player.giveResource(Resource.WOOD, 4);
    player.giveResource(Resource.BRICK, 4);

    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);
    BoardService boardService = new BoardService(mock(SimpMessagingTemplate.class), gameState);
    DropCardsAction action = new DropCardsAction();
    GameContext ctx = new GameContext(gameState, mock(SimpMessagingTemplate.class), boardService, null, mock(GameCommandSink.class));
    action.onStart(ctx);

    assertFalse(action.validateAction(ctx, new GameStep(
        TurnPhase.DROP_CARDS_ACTION,
        new DropCardsAction.DropCardsMetaData("p1", List.of(Resource.WOOD, Resource.WOOD, Resource.WOOD, Resource.WOOD, Resource.WOOD))
    )));
    assertTrue(action.validateAction(ctx, new GameStep(
        TurnPhase.DROP_CARDS_ACTION,
        new DropCardsAction.DropCardsMetaData("p1", List.of(Resource.WOOD, Resource.WOOD, Resource.BRICK, Resource.BRICK))
    )));
    assertEquals(2, player.getResources().get(Resource.WOOD));
    assertEquals(2, player.getResources().get(Resource.BRICK));
  }

  private Map<Resource, Integer> emptyResources() {
    return new HashMap<>(Map.of(
        Resource.WOOD, 0,
        Resource.WHEAT, 0,
        Resource.SHEEP, 0,
        Resource.STONE, 0,
        Resource.BRICK, 0
    ));
  }
}
