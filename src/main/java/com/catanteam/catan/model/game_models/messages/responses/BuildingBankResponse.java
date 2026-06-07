package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.game_models.Player;

public class BuildingBankResponse {
  private final int roads;
  private final int houses;
  private final int upgrades;
  private final Color color;

  public BuildingBankResponse(Player player) {
    this.roads = player.getBuildingBank().getRoads();
    this.houses = player.getBuildingBank().getHouses();
    this.upgrades = player.getBuildingBank().getUpgrades();
    this.color = player.getColor();
  }

  public int getRoads() {
    return roads;
  }

  public int getHouses() {
    return houses;
  }

  public int getUpgrades() {
    return upgrades;
  }

  public Color getColor() {
    return color;
  }
}
