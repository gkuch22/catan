package com.catanteam.catan.model.board_models;

import lombok.Data;

@Data
public class Edge {

  public enum EdgeType {
    VERTICAL,
    DIAGONAL
  }

  private final int row;
  private final int col;
  private Road road;

  public EdgeType getEdgeType() {
    return row % 2 == 0 ? EdgeType.DIAGONAL : EdgeType.VERTICAL;
  }

}

