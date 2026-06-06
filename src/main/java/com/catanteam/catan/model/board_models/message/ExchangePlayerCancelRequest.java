package com.catanteam.catan.model.board_models.message;

import lombok.Data;

@Data
public class ExchangePlayerCancelRequest {
  private String offerId;
  private String playerId;
}
