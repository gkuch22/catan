package com.catanteam.catan.model.board_models.message;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import lombok.Data;

@Data
public class UpgradeHouseRequest {
  private int row;
  private int col;
  private String playerId;
  private int turnId;
  private TurnPhase turnPhase;
}
