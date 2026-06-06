package com.catanteam.catan.model.board_models.message;

import lombok.Data;

@Data
public class ExchangePlayerConfirmRequest {
  private String offerId;
  private String playerId;
  private String acceptingPlayerId;
}
