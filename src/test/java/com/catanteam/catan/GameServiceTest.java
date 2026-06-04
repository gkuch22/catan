package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.devcards.DevCard;
import com.catanteam.catan.model.game_models.devcards.DevCardOrginizer;
import com.catanteam.catan.model.game_models.devcards.DevCardUseResult;
import com.catanteam.catan.service.BoardService;
import com.catanteam.catan.service.GameService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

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

}
