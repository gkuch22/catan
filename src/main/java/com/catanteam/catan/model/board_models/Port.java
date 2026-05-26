package com.catanteam.catan.model.board_models;

import lombok.Data;

@Data
public class Port {

  public enum PortType {
    WOOD,
    BRICK,
    SHEEP,
    STONE,
    WHEAT,
    THREE
  }

  private final PortType portType;

}
