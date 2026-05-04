package com.catanteam.catan.service;

import com.catanteam.catan.model.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BoardService {

  private static final int[] VERTEX_ROW_COUNTS = {3, 4, 4, 5, 5, 6, 6, 5, 5, 4, 4, 3};

  private static final int[] EDGE_ROW_COUNTS = {6, 4, 8, 5, 10, 6, 10, 5, 8, 4, 6};

  private static final int[] HEX_ROW_COUNTS = {3, 4, 5, 4, 3};

  private static final Map<Resource, Integer> RESOURCE_COUNTS = Map.ofEntries(
          Map.entry(Resource.WOOD, 4),
          Map.entry(Resource.WHEAT, 4),
          Map.entry(Resource.SHEEP, 4),
          Map.entry(Resource.STONE, 3),
          Map.entry(Resource.BRICK, 3),
          Map.entry(Resource.DESERT, 1)
  );

  public Board initBoard(){
    Vertex[][] vertices = buildVertexMatrix();
    Edge[][] edges = buildEdgeMatrix();
    Hex[][] hexes = buildHexMatrix();
    return new Board(vertices, edges, hexes);
  }

  private Vertex[][] buildVertexMatrix() {
    Vertex[][] vertices = new Vertex[VERTEX_ROW_COUNTS.length][];
    for (int row = 0; row < VERTEX_ROW_COUNTS.length; row++) {
      vertices[row] = new Vertex[VERTEX_ROW_COUNTS[row]];
      for (int col = 0; col < VERTEX_ROW_COUNTS[row]; col++) {
        vertices[row][col] = new Vertex(row, col);
      }
    }
    return vertices;
  }

  private Edge[][] buildEdgeMatrix() {
    Edge[][] edges = new Edge[EDGE_ROW_COUNTS.length][];
    for (int row = 0; row < EDGE_ROW_COUNTS.length; row++) {
      edges[row] = new Edge[EDGE_ROW_COUNTS[row]];
      for (int col = 0; col < EDGE_ROW_COUNTS[row]; col++) {
        edges[row][col] = new Edge(row, col);
      }
    }
    return edges;
  }

  private Hex[][] buildHexMatrix() {
    Hex[][] hexes = new Hex[HEX_ROW_COUNTS.length][];
    List<Resource> resources = getResourceList();
    int resourceIndex = 0;
    for (int row = 0; row < HEX_ROW_COUNTS.length; row++) {
      hexes[row] = new Hex[HEX_ROW_COUNTS[row]];
      for (int col = 0; col < HEX_ROW_COUNTS[row]; col++) {
        hexes[row][col] = new Hex(row, col, resources.get(resourceIndex++), 7); // TODO
      }
    }
    return hexes;
  }

  private static List<Resource> getResourceList(){
    List<Resource> resources = new ArrayList<>();
    for(Map.Entry<Resource, Integer> entry : RESOURCE_COUNTS.entrySet()){
      Resource resource = entry.getKey();
      int count = entry.getValue();
      for(int i = 0; i < count; i++){
        resources.add(resource);
      }
    }
    Collections.shuffle(resources);
    return resources;
  }

}
