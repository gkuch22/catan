package com.catanteam.catan.model.board_models.message;
import lombok.Data;

@Data
public class BuildHouseRequest {
  private int row;
  private int col;
  private String playerId;
}

