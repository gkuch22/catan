package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.RoadAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.RoadBuildingRoadAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.devcards.handlers.RoadBuildingHandler;
import com.catanteam.catan.service.BoardService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoadBuildingHandlerTest {

  @Test
  void insertsTwoDevCardRoadActionsIntoCurrentEvent() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);

    SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    BoardService boardService = mock(BoardService.class);
    when(boardService.canBuildRoad(eq(0), eq(0), anyString())).thenReturn(true);
    when(boardService.canBuildRoad(eq(0), eq(1), anyString())).thenReturn(true);
    GameCommandSink commandSink = mock(GameCommandSink.class);
    GameContext ctx = new GameContext(gameState, messagingTemplate, boardService, null, commandSink);
    TurnEvent turnEvent = new TurnEvent(5_000L, List.of(new PlayAction()), ctx);
    gameState.setCurrentTurn(new TurnState(List.of(turnEvent)));

    new RoadBuildingHandler().handleDev(ctx);

    assertInstanceOf(RoadBuildingRoadAction.class, turnEvent.getCurrAction());
    assertEquals(65_000L, turnEvent.getDuration());

    turnEvent.endAction(new GameStep(TurnPhase.ROAD_ACTION, new RoadAction.RoadMetaData(0, 0)));
    assertInstanceOf(RoadBuildingRoadAction.class, turnEvent.getCurrAction());

    turnEvent.endAction(new GameStep(TurnPhase.ROAD_ACTION, new RoadAction.RoadMetaData(0, 1)));
    assertInstanceOf(PlayAction.class, turnEvent.getCurrAction());
  }
}
