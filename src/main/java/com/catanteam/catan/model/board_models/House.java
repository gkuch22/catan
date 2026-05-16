package com.catanteam.catan.model.board_models;


import lombok.Data;

@Data
public class House {

  public enum HouseType {
    SMALL,
    BIG
  }

  private final int row;
  private final int col;
  private final HouseType houseType;
  private final Color color;

}
