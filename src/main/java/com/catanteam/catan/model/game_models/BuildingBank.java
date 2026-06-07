package com.catanteam.catan.model.game_models;

import lombok.Data;

@Data
public class BuildingBank {
  public static final int INITIAL_ROADS = 15;
  public static final int INITIAL_HOUSES = 5;
  public static final int INITIAL_UPGRADES = 4;

  private int roads = INITIAL_ROADS;
  private int houses = INITIAL_HOUSES;
  private int upgrades = INITIAL_UPGRADES;

  public boolean hasRoad() {
    return roads > 0;
  }

  public boolean hasHouse() {
    return houses > 0;
  }

  public boolean hasUpgrade() {
    return upgrades > 0;
  }

  public boolean takeRoad() {
    if (!hasRoad()) {
      return false;
    }
    roads--;
    return true;
  }

  public boolean takeHouse() {
    if (!hasHouse()) {
      return false;
    }
    houses--;
    return true;
  }

  public boolean takeUpgradeAndReturnHouse() {
    if (!hasUpgrade()) {
      return false;
    }
    upgrades--;
    houses++;
    return true;
  }
}
