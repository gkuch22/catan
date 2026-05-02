package com.catanteam.catan.model;

import lombok.Data;

@Data
public class Hex {

  private final int row;
  private final int col;
  private final Resource resource;
  private final int diceNumber;

}
