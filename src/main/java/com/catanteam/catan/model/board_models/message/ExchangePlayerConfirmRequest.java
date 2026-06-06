package com.catanteam.catan.model.board_models.message;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import lombok.Data;

@Data
public class ExchangePlayerConfirmRequest {
  private String offerId;
  private String playerId;
  private String acceptingPlayerId;
  private int turnId;
  private TurnPhase turnPhase;
}
