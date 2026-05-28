package com.catanteam.catan.model.board_models;

import lombok.Data;

@Data
public class Robber {

  private final int row;
  private final int col;

  public boolean robberStandsHere(int r, int c){
    return this.row == r && this.col == c;
  }

}
