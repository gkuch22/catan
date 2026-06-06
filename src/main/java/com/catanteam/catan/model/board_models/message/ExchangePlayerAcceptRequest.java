package com.catanteam.catan.model.board_models.message;

import lombok.Data;

@Data
public class ExchangePlayerAcceptRequest {
  private String offerId;
  private String playerId;
}
