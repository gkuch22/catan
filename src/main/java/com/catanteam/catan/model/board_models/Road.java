package com.catanteam.catan.model.board_models;

import lombok.Data;

@Data
public class Road {
  private final int row;
  private final int col;
  private final String ownerId;
}
