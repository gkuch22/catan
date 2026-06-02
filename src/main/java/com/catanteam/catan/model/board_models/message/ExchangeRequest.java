package com.catanteam.catan.model.board_models.message;


import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import lombok.Data;

import java.util.Map;

@Data
public class ExchangeRequest {
  private Map<Resource, Integer> offering;
  private Map<Resource, Integer> requesting;
  private String playerId;
  private int turnId;
  private TurnPhase turnPhase;
}
