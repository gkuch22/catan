package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.board_models.BoardConstants;
import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.board_models.ResourceBank;
import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.AdvanceTurnResponseType;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.DiceAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.devcards.DevCard;
import com.catanteam.catan.model.game_models.devcards.DevCardOrginizer;
import com.catanteam.catan.model.game_models.devcards.DevCardUseResult;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.GameSyncResponse;
import com.catanteam.catan.model.game_models.messages.responses.GeneralResponse;
import com.catanteam.catan.service.BoardService;
import com.catanteam.catan.service.GameService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@SpringBootTest
class GameServiceTest {

  @Test
  void testCopyPlayersToGameState() {
    // GameService gameService = new GameService();
    // PlayerLobbyState[] players = new PlayerLobbyState[] {
    //   new PlayerLobbyState("a", "Player 1"),
    //   new PlayerLobbyState("b", "Player 2"),
    //   new PlayerLobbyState("c", "Player 3"),
    //   new PlayerLobbyState("d", "Player 4")
    // };
    // gameService.copyPlayersToGameState(players);
    
    // assert(gameService.getPlayerOrder().size() == 4);
    // assert(gameService.getPlayerOrder().contains("a"));
    // assert(gameService.getPlayerOrder().contains("b"));
    // assert(gameService.getPlayerOrder().contains("c"));
    // assert(gameService.getPlayerOrder().contains("d"));
  }

  @Test
  void playerCannotUseMoreThanOneDevCardOnSameTurn() throws Exception {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    BoardService boardService = new BoardService(messagingTemplate, gameState);
    GameService gameService = new GameService(messagingTemplate, gameState, boardService, new DevCardOrginizer());

    gameState.setCurrentPlayerIndex(0);
    gameState.incTurnId();
    List<TurnEvent> turnEvents = new ArrayList<>();
    GameContext ctx = new GameContext(gameState, messagingTemplate, boardService, null, mock(GameCommandSink.class));
    turnEvents.add(new TurnEvent(0, List.of(new PlayAction()), ctx));
    gameState.setCurrentTurn(new TurnState(turnEvents));

    Method useDevCard = GameService.class.getDeclaredMethod(
        "useDevCardInternal",
        DevCard.class,
        String.class,
        int.class,
        TurnPhase.class
    );
    useDevCard.setAccessible(true);

    assertEquals(
        DevCardUseResult.OK,
        useDevCard.invoke(gameService, DevCard.KNIGHT, "p1", gameState.getTurnId(), TurnPhase.PLAYER_ACTION)
    );
    gameState.setCurrentTurn(new TurnState(List.of(new TurnEvent(0, List.of(new PlayAction()), ctx))));

    assertEquals(
        DevCardUseResult.CARD_ALREADY_USED_THIS_TURN,
        useDevCard.invoke(gameService, DevCard.MONOPOLY, "p1", gameState.getTurnId(), TurnPhase.PLAYER_ACTION)
    );
  }

  @Test
  void exchangeRejectedOutsidePlayerActionPhase() throws Exception {
    GameService gameService = createGameServiceWithPhase(TurnPhase.DICE_ACTION);

    assertEquals(
        AdvanceTurnResponseType.PHASE_MISMATCH,
        gameService.submitExchangeBank(
            Map.of(Resource.WOOD, 4),
            Map.of(Resource.BRICK, 1),
            "p1",
            gameService.getTurnId(),
            TurnPhase.DICE_ACTION
        )
    );
  }

  @Test
  void exchangeAcceptedDuringPlayerActionPhase() throws Exception {
    GameService gameService = createGameServiceWithPhase(TurnPhase.PLAYER_ACTION);

    assertEquals(
        AdvanceTurnResponseType.OK,
        gameService.submitExchangeBank(
            Map.of(Resource.WOOD, 4),
            Map.of(Resource.BRICK, 1),
            "p1",
            gameService.getTurnId(),
            TurnPhase.PLAYER_ACTION
        )
    );
  }

  @Test
  void bankExchangeAcceptsSparseResourceMaps() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);
    BoardService boardService = new BoardService(mock(SimpMessagingTemplate.class), gameState);
    boardService.resourceBank = new ResourceBank(BoardConstants.INITIAL_RESOURCE_BANK);

    assertDoesNotThrow(() -> boardService.exchangeBank(
        Map.of(Resource.WOOD, 4),
        Map.of(Resource.BRICK, 1),
        "p1"
    ));

    assertEquals(6, player.getResources().get(Resource.WOOD));
    assertEquals(11, player.getResources().get(Resource.BRICK));
  }

  @Test
  void publicEventSequenceIsAssignedReportedBySyncAndResetForNewGame() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);
    SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    BoardService boardService = new BoardService(messagingTemplate, gameState);
    GameContext ctx = new GameContext(gameState, messagingTemplate, boardService, null, mock(GameCommandSink.class));

    GeneralResponse first = new GeneralResponse("ok", EventType.TIMER_STARTED.name(), "p1", 1, TurnPhase.DICE_ACTION);
    GeneralResponse second = new GeneralResponse("ok", EventType.DICE_TOBE_ROLLED.name(), "p1", 1, TurnPhase.DICE_ACTION);

    ctx.publishPublicEvent("/topic/game/event", first);
    ctx.publishPublicEvent("/topic/game/event", second);

    assertEquals(1L, first.getPublicEventSequence());
    assertEquals(2L, second.getPublicEventSequence());
    assertEquals(2L, gameState.getPublicEventSequence());

    GameService gameService = new GameService(messagingTemplate, gameState, boardService, new DevCardOrginizer());
    gameState.setCurrentPlayerIndex(0);
    gameService.syncGameInternal("p1");

    ArgumentCaptor<Object> syncCaptor = ArgumentCaptor.forClass(Object.class);
    verify(messagingTemplate).convertAndSend(eq("/topic/player/p1/sync"), syncCaptor.capture());
    GameSyncResponse syncResponse = (GameSyncResponse) syncCaptor.getValue();
    assertEquals(2L, syncResponse.getPublicEventSequence());
    assertEquals(2L, gameState.getPublicEventSequence());

    gameService.copyPlayersToGameState(new PlayerLobbyState[] { new PlayerLobbyState("p1", "Player 1") });

    assertEquals(0L, gameState.getPublicEventSequence());
  }

  private GameService createGameServiceWithPhase(TurnPhase phase) throws Exception {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    BoardService boardService = new BoardService(messagingTemplate, gameState);
    GameService gameService = new GameService(messagingTemplate, gameState, boardService, new DevCardOrginizer());

    gameState.setCurrentPlayerIndex(0);
    gameState.incTurnId();
    GameContext ctx = new GameContext(gameState, messagingTemplate, boardService, null, mock(GameCommandSink.class));
    TurnEvent turnEvent = new TurnEvent(
        0,
        List.of(phase == TurnPhase.DICE_ACTION ? new DiceAction() : new PlayAction()),
        ctx
    );
    gameState.setCurrentTurn(new TurnState(List.of(turnEvent)));

    Field gameLoopThread = GameService.class.getDeclaredField("gameLoopThread");
    gameLoopThread.setAccessible(true);
    gameLoopThread.set(gameService, Thread.currentThread());

    return gameService;
  }

}
