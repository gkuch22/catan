package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.board_models.Hex;
import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.board_models.Robber;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.KnightMoveRobberAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.KnightTakeResourceAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.achievements.Achievement;
import com.catanteam.catan.model.game_models.achievements.AchievementType;
import com.catanteam.catan.model.game_models.achievements.LargestArmyAchievement;
import com.catanteam.catan.model.game_models.devcards.handlers.KnightHandler;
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

class KnightHandlerTest {

  @Test
  void insertsMoveRobberThenTakeResourceActionsIntoCurrentEvent() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);

    SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    BoardService boardService = mock(BoardService.class);
    when(boardService.canMoveRobberTo(0, 1)).thenReturn(true);
    when(boardService.getRobber()).thenReturn(new Robber(0, 1));
    when(boardService.getHexAt(0, 1)).thenReturn(new Hex(0, 1, Resource.WOOD));
    when(boardService.getOtherHouseOwnerIdsAroundHex(0, 1, "p1")).thenReturn(List.of("p2", "p3"));
    GameCommandSink commandSink = mock(GameCommandSink.class);
    GameContext ctx = new GameContext(
        gameState,
        messagingTemplate,
        boardService,
        Map.<AchievementType, Achievement>of(AchievementType.LARGEST_ARMY, new LargestArmyAchievement()),
        commandSink
    );
    TurnEvent turnEvent = new TurnEvent(5_000L, List.of(new PlayAction()), ctx);
    gameState.setCurrentTurn(new TurnState(List.of(turnEvent)));

    new KnightHandler().handleDev(ctx);

    assertInstanceOf(KnightMoveRobberAction.class, turnEvent.getCurrAction());
    assertEquals(35_000L, turnEvent.getDuration());

    turnEvent.endAction(new GameStep(
        TurnPhase.KNIGHT_MOVE_ROBBER_ACTION,
        new KnightMoveRobberAction.KnightMoveRobberMetaData(0, 1)
    ));
    assertInstanceOf(KnightTakeResourceAction.class, turnEvent.getCurrAction());

    turnEvent.endAction(new GameStep(
        TurnPhase.KNIGHT_TAKE_RESOURCE_ACTION,
        new KnightTakeResourceAction.KnightTakeResourceMetaData("p2")
    ));
    assertInstanceOf(PlayAction.class, turnEvent.getCurrAction());
    verify(boardService).moveRobber(eq(0), eq(1));
    verify(boardService).stealRandomResourceFromPlayer(eq("p2"), eq("p1"));
  }
}
