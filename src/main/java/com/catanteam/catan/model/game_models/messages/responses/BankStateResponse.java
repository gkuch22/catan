package com.catanteam.catan.model.game_models.messages.responses;

import com.catanteam.catan.model.board_models.Resource;

import java.util.Map;

public class BankStateResponse {
  private final Map<Resource, Integer> resources;
  private final Integer devCardsLeft;

  public BankStateResponse(Map<Resource, Integer> resources, Integer devCardsLeft) {
    this.resources = resources;
    this.devCardsLeft = devCardsLeft;
  }

  public Map<Resource, Integer> getResources() {
    return resources;
  }

  public Integer getDevCardsLeft() {
    return devCardsLeft;
  }
}
