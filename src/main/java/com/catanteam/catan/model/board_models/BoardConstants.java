package com.catanteam.catan.model.board_models;

import java.util.List;
import java.util.Map;

public class BoardConstants {

  public static final int[] VERTEX_ROW_COUNTS = {3, 4, 4, 5, 5, 6, 6, 5, 5, 4, 4, 3};

  public static final int[] EDGE_ROW_COUNTS = {6, 4, 8, 5, 10, 6, 10, 5, 8, 4, 6};

  public static final int[] HEX_ROW_COUNTS = {3, 4, 5, 4, 3};

  public static final Map<Resource, Integer> HEX_RESOURCES = Map.ofEntries(
          Map.entry(Resource.WOOD, 4),
          Map.entry(Resource.WHEAT, 4),
          Map.entry(Resource.SHEEP, 4),
          Map.entry(Resource.STONE, 3),
          Map.entry(Resource.BRICK, 3),
          Map.entry(Resource.DESERT, 1)
  );

  public static final List<Integer> HEX_NUMBERS = List.of(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12);

  public static final Map<Resource, Integer> INITIAL_RESOURCE_BANK = Map.of(
          Resource.WOOD, 19,
          Resource.WHEAT, 19,
          Resource.SHEEP, 19,
          Resource.STONE, 19,
          Resource.BRICK, 19
  );

  public static final int[][] PORT_VERTICES = {
          {0,0, 1,0},
          {0,1, 1,2},
          {2,3, 3,4},
          {5,5, 6,5},
          {8,4, 9,3},
          {10,2, 11,1},
          {10,0, 11,0},
          {7,0, 8,0},
          {3,0, 4,0}
  };

  public static final Port.PortType[] PORTS = {
          Port.PortType.WOOD,
          Port.PortType.BRICK,
          Port.PortType.STONE,
          Port.PortType.SHEEP,
          Port.PortType.WHEAT,
          Port.PortType.THREE,
          Port.PortType.THREE,
          Port.PortType.THREE,
          Port.PortType.THREE
  };

  public static final Color[] PLAYER_COLORS = new Color[]{Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW};

}
