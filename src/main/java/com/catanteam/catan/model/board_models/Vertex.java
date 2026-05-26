package com.catanteam.catan.model.board_models;

import lombok.Data;

@Data
public class Vertex {

  private final int row;
  private final int col;
  private House house;
  private Port port;

}
