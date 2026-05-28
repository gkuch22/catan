package com.catanteam.catan.model.board_models;

import lombok.Data;

@Data
public class Board {

  private final Vertex[][] vertexMatrix;
  private final Edge[][] edgeMatrix;
  private final Hex[][] hexMatrix;
  private final Robber robber;

  public Vertex getVertexAt(int row, int col) {
    return vertexMatrix[row][col];
  }
  public Edge getEdgeAt(int row, int col) {
    return edgeMatrix[row][col];
  }
  public Hex getHexAt(int row, int col) {
    return hexMatrix[row][col];
  }

}
