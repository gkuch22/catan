package com.catanteam.catan.model.board_models.message;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PlayerExchangeAcceptedResponse {
  private String offerId;
  private String fromPlayerId;
}
