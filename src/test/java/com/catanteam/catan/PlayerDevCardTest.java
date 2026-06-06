package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.devcards.DevCard;
import com.catanteam.catan.model.game_models.devcards.OwnedDevCard;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerDevCardTest {

  @Test
  void initializesWithOneOfEachDevCard() {
    Player player = new Player("Player 1", "p1", Color.RED);

    for (DevCard devCard : DevCard.values()) {
      assertEquals(1, player.getDevCards().get(devCard));
    }
  }

  @Test
  void remembersTurnCardWasBoughtAndBlocksSameTurnPlay() {
    Player player = new Player("Player 1", "p1", Color.RED);
    removeInitialCard(player, DevCard.KNIGHT);

    player.giveDevCard(DevCard.KNIGHT, 1, 3);

    assertEquals(1, player.getDevCards().get(DevCard.KNIGHT));
    assertTrue(player.hasDevCardBoughtThisTurn(DevCard.KNIGHT, 3));
    assertFalse(player.hasPlayableDevCard(DevCard.KNIGHT, 3));
    assertTrue(player.hasPlayableDevCard(DevCard.KNIGHT, 4));
  }

  @Test
  void removesOnlyThePlayedOwnedCard() {
    Player player = new Player("Player 1", "p1", Color.RED);
    removeInitialCard(player, DevCard.MONOPOLY);
    player.giveDevCard(DevCard.MONOPOLY, 1, 2);
    player.giveDevCard(DevCard.MONOPOLY, 1, 4);

    Optional<OwnedDevCard> playable = player.getPlayableDevCard(DevCard.MONOPOLY, 4);

    assertTrue(playable.isPresent());
    assertTrue(player.removeDevCard(playable.get()));
    assertEquals(1, player.getDevCards().get(DevCard.MONOPOLY));
    assertTrue(player.hasDevCardBoughtThisTurn(DevCard.MONOPOLY, 4));
    assertFalse(player.hasPlayableDevCard(DevCard.MONOPOLY, 4));
  }

  @Test
  void remembersTurnDevCardWasUsed() {
    Player player = new Player("Player 1", "p1", Color.RED);

    assertFalse(player.hasUsedDevCardOnTurn(5));

    player.markDevCardUsedOnTurn(5);

    assertTrue(player.hasUsedDevCardOnTurn(5));
    assertFalse(player.hasUsedDevCardOnTurn(6));
  }

  private void removeInitialCard(Player player, DevCard devCard) {
    Optional<OwnedDevCard> initialCard = player.getPlayableDevCard(devCard, 0);

    assertTrue(initialCard.isPresent());
    assertTrue(player.removeDevCard(initialCard.get()));
  }
}
