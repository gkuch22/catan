package com.catanteam.catan;

import com.catanteam.catan.model.game_models.BuildingBank;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildingBankTest {

  @Test
  void startsWithCatanPieceCounts() {
    BuildingBank bank = new BuildingBank();

    assertEquals(15, bank.getRoads());
    assertEquals(5, bank.getHouses());
    assertEquals(4, bank.getUpgrades());
  }

  @Test
  void upgradingReturnsSettlementAndConsumesUpgrade() {
    BuildingBank bank = new BuildingBank();
    bank.takeHouse();

    assertTrue(bank.takeUpgradeAndReturnHouse());

    assertEquals(5, bank.getHouses());
    assertEquals(3, bank.getUpgrades());
  }

  @Test
  void cannotTakeMorePiecesThanAvailable() {
    BuildingBank bank = new BuildingBank();

    for (int i = 0; i < 15; i++) {
      assertTrue(bank.takeRoad());
    }
    for (int i = 0; i < 5; i++) {
      assertTrue(bank.takeHouse());
    }
    for (int i = 0; i < 4; i++) {
      assertTrue(bank.takeUpgradeAndReturnHouse());
    }

    assertFalse(bank.takeRoad());
    assertFalse(bank.takeUpgradeAndReturnHouse());
    assertEquals(0, bank.getRoads());
    assertEquals(0, bank.getUpgrades());
  }
}
