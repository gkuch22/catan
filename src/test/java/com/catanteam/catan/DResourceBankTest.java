package com.catanteam.catan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.catanteam.catan.model.game_models.devcards.DevBank;
import com.catanteam.catan.model.game_models.devcards.DevCard;

class DResourceBankTest {
  @Test
  void initializesWithFullDevelopmentCardDeck() {
    DevBank bank = new DevBank();

    int knightCount = 0;
    int victoryPointCount = 0;
    int roadBuildingCount = 0;
    int yearOfPlentyCount = 0;
    int monopolyCount = 0;

    while (bank.hasCards()) {
      DevCard card = bank.get();
      if (card == DevCard.KNIGHT) knightCount++;
      if (card == DevCard.VICTORY_POINT) victoryPointCount++;
      if (card == DevCard.ROAD_BUILDING) roadBuildingCount++;
      if (card == DevCard.YEAR_OF_PLENTY) yearOfPlentyCount++;
      if (card == DevCard.MONOPOLY) monopolyCount++;
    }

    assertEquals(14, knightCount);
    assertEquals(5, victoryPointCount);
    assertEquals(2, roadBuildingCount);
    assertEquals(2, yearOfPlentyCount);
    assertEquals(2, monopolyCount);
    assertFalse(bank.hasCards());
  }
}
