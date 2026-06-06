package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameCommandSink;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.MonopolyAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.PlayAction;
import com.catanteam.catan.model.game_models.devcards.handlers.MonopolyHandler;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.MonopolyActionResponse;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MonopolyHandlerTest {

  @Test
  void insertsMonopolyActionIntoCurrentEventForTenSeconds() {
    Player player = new Player("Player 1", "p1", Color.RED);
    GameState gameState = new GameState(Map.of("p1", player), List.of("p1"));
    gameState.setCurrentPlayerIndex(0);

    SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    GameCommandSink commandSink = mock(GameCommandSink.class);
    GameContext ctx = new GameContext(gameState, messagingTemplate, null, null, commandSink);
    TurnEvent turnEvent = new TurnEvent(5_000L, List.of(new PlayAction()), ctx);
    gameState.setCurrentTurn(new TurnState(List.of(turnEvent)));

    new MonopolyHandler().handleDev(ctx);

    assertInstanceOf(MonopolyAction.class, turnEvent.getCurrAction());
    assertEquals(15_000L, turnEvent.getDuration());
    var messageCaptor = forClass(Object.class);
    verify(messagingTemplate, atLeastOnce()).convertAndSend(eq(MonopolyAction.TOPIC), messageCaptor.capture());
    assertTrue(messageCaptor.getAllValues().stream().anyMatch(message ->
        message instanceof MonopolyActionResponse response
            && EventType.MONOPOLY_ACTION_STARTED.name().equals(response.getType())
    ));

    assertTrue(turnEvent.completeOnTimeout());
  }
}
