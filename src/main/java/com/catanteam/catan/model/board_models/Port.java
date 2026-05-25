package com.catanteam.catan.model.board_models;

public record Port(PortType portType) {

  public enum PortType {
    WOOD,
    BRICK,
    SHEEP,
    STONE,
    WHEAT,
    THREE
  }

}
