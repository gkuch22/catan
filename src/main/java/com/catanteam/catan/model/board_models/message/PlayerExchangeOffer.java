package com.catanteam.catan.model.board_models.message;


import com.catanteam.catan.model.board_models.Resource;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

@Data
@AllArgsConstructor
public class PlayerExchangeOffer {
  private String offerId;
  private String fromPlayerId;
  private Map<Resource, Integer> offering;
  private Map<Resource, Integer> requesting;
}
