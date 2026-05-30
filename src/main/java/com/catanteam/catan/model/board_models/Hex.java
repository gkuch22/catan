package com.catanteam.catan.model.board_models;

import lombok.Data;

@Data
public class Hex {

  private final int row;
  private final int col;
  private final Resource resource;
  private int diceNumber;
  private Robber robber;

}
