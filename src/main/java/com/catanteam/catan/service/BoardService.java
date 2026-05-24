package com.catanteam.catan.service;

import com.catanteam.catan.model.board_models.*;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.HouseAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.RoadAction;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@Slf4j
public class BoardService {

  private static final int[] VERTEX_ROW_COUNTS = {3, 4, 4, 5, 5, 6, 6, 5, 5, 4, 4, 3};

  private static final int[] EDGE_ROW_COUNTS = {6, 4, 8, 5, 10, 6, 10, 5, 8, 4, 6};

  private static final int[] HEX_ROW_COUNTS = {3, 4, 5, 4, 3};

  private static final Map<Resource, Integer> HEX_RESOURCES = Map.ofEntries(
          Map.entry(Resource.WOOD, 4),
          Map.entry(Resource.WHEAT, 4),
          Map.entry(Resource.SHEEP, 4),
          Map.entry(Resource.STONE, 3),
          Map.entry(Resource.BRICK, 3),
          Map.entry(Resource.DESERT, 1)
  );

  private static final List<Integer> HEX_NUMBERS = List.of(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12);

  private Board board;
  private final GameState gameState;

  public BoardService(GameState state){
    this.gameState = state;
  }


  public Board buildHouse(int row, int col, String playerId) {
    Vertex vertex = this.board.getVertexAt(row, col);

    // if(row == 4 && col == 1){ // TODO WASASHLELIA PIRVELI SAXLIS CHASADGMELAD
    //   House newHouse = new House(row, col, playerId, House.HouseType.SMALL);
    //   vertex.setHouse(newHouse);
    // }

    if(vertex.getHouse() != null){
      log.error("house already exists on vertex[{}][{}]", row, col);
      return this.board;
    }
    if(vertexHasHousesNear(row, col)){
      log.error("house already exists near vertex[{}][{}]", row, col);
      return this.board;
    }

    int cycles = this.gameState.getCycle();

    if(cycles<2){
      
      System.out.println("House action to End " + cycles);
      boolean ans = this.gameState.getCurrentTurn().endCurrentEvent(
        new GameStep(TurnPhase.HOUSE_ACTION, new HouseAction.HouseMetaData(row,col))
      );
      
      if(ans){
        House newHouse = new House(row, col, playerId, House.HouseType.SMALL); 
        vertex.setHouse(newHouse);
      }

      return this.board;
    }
    
    if(!vertexOwnsRoadNear(row, col, playerId)){
      log.error("does not own road around vertex[{}][{}]", row, col);
      return this.board;
    }
    
    System.out.println("House puted");
    House newHouse = new House(row, col, playerId, House.HouseType.SMALL); // TODO
    vertex.setHouse(newHouse);

    // System.out.println("House action to End");
    // this.gameState.getCurrentTurn().endCurrentEvent(new GameStep(TurnPhase.HOUSE_ACTION, null));

    return this.board;
  }

  public HouseAction.RandomHouseData buildHouseAtRandomLocation(String playerId) {
    List<Vertex> possibleVertices = new ArrayList<>();
    Vertex[][] vertices = this.board.getVertexMatrix();

    for(int row = 0; row < vertices.length; row++){
      for(int col = 0; col < vertices[row].length; col++){
        Vertex vertex = vertices[row][col];
        if(vertex.getHouse() == null && !vertexHasHousesNear(row, col)){
          possibleVertices.add(vertex);
        }
      }
    }

    if(possibleVertices.isEmpty()){
      log.error("no available random location for house");
      return new HouseAction.RandomHouseData(this.board, -1, -1);
    }

    Vertex randomVertex = possibleVertices.get(new Random().nextInt(possibleVertices.size()));
    House newHouse = new House(randomVertex.getRow(), randomVertex.getCol(), playerId, House.HouseType.SMALL);
    randomVertex.setHouse(newHouse);

    return new HouseAction.RandomHouseData(this.board, randomVertex.getRow(), randomVertex.getCol());
  }

  private boolean vertexOwnsRoadNear(int row, int col, String playerId) {
    List<Edge> neighEdges = getVertexEdges(row, col);
    for(Edge edge : neighEdges){
      if(edge.getRoad() != null && playerId.equals(edge.getRoad().getOwnerId())) return true;
    }
    return false;
  }

  private boolean vertexHasHousesNear(int row, int col){
    List<Vertex> neighVertices = new ArrayList<>();

    List<Edge> neighEdges = getVertexEdges(row, col);
    for(Edge currEdge : neighEdges){
      List<Vertex> edgeVertices = getEdgeVertices(currEdge.getRow(), currEdge.getCol());
      for(Vertex currVertex : edgeVertices){
        if(currVertex.getRow() == row && currVertex.getCol() == col) continue;
        neighVertices.add(currVertex);
      }
    }
    for(Vertex currVertex : neighVertices){
      if(currVertex.getHouse() != null) return true;
    }
    return false;
  }


  public Board upgradeHouse(int row, int col, String playerId) {
    Vertex vertex = this.board.getVertexAt(row, col);
    if(vertex.getHouse() != null
        && playerId.equals(vertex.getHouse().getOwnerId())
        && vertex.getHouse().getHouseType() == House.HouseType.SMALL){
      House newHouse = new House(row, col, playerId, House.HouseType.BIG); // TODO
      vertex.setHouse(newHouse);
    }
    return this.board;
  }


  public Board buildRoad(int row, int col, String playerId) {
    Edge edge = this.board.getEdgeAt(row, col);
    if(edge.getRoad() != null){
      log.error("road already exists on edge[{}][{}]", row, col);
      return this.board;
    }
    if(!edgeOwnsHouseNear(row, col, playerId) && !edgeOwnsRoadNear(row, col, playerId)){
      log.error("does not own house or road around edge[{}][{}]", row, col);
      return this.board;
    }

    
    System.out.println("House action to End");
    boolean ans = this.gameState.getCurrentTurn().endCurrentEvent(
      new GameStep(TurnPhase.ROAD_ACTION, new RoadAction.RoadMetaData(row, col)));
    
    if(ans==false){
      return this.board;
    }

    Road newRoad = new Road(row, col, playerId);
    edge.setRoad(newRoad);

    return this.board;
  }

  public Board buildRoadAtRandomLocationNearVertex(int vertexRow, int vertexCol, String playerId) {
    List<Edge> possibleEdges = new ArrayList<>();
    List<Edge> vertexEdges = getVertexEdges(vertexRow, vertexCol);

    for(Edge edge : vertexEdges){
      if(edge.getRoad() == null){
        possibleEdges.add(edge);
      }
    }

    if(possibleEdges.isEmpty()){
      log.error("no available random road location near vertex[{}][{}]", vertexRow, vertexCol);
      return this.board;
    }

    Edge randomEdge = possibleEdges.get(new Random().nextInt(possibleEdges.size()));
    Road newRoad = new Road(randomEdge.getRow(), randomEdge.getCol(), playerId);
    randomEdge.setRoad(newRoad);

    return this.board;
  }

  public boolean edgeIsNearVertex(int edgeRow, int edgeCol, int vertexRow, int vertexCol) {
    List<Edge> vertexEdges = getVertexEdges(vertexRow, vertexCol);

    for(Edge edge : vertexEdges){
      if(edge.getRow() == edgeRow && edge.getCol() == edgeCol){
        return true;
      }
    }

    return false;
  }

  private boolean edgeOwnsRoadNear(int row, int col, String playerId) {
    List<Vertex> neighVertices = getEdgeVertices(row, col);
    for(Vertex currVertex : neighVertices){
      if(currVertex.getHouse() != null && !playerId.equals(currVertex.getHouse().getOwnerId())) continue;
      List<Edge> vertexEdges = getVertexEdges(currVertex.getRow(), currVertex.getCol());
      for(Edge currEdge : vertexEdges){
        if(currEdge.getRow() == row && currEdge.getCol() == col) continue;
        if(currEdge.getRoad() != null && playerId.equals(currEdge.getRoad().getOwnerId())) return true;
      }
    }
    return false;
  }

  private List<Edge> getVertexEdges(int row, int col){
    List<Edge> result =  new ArrayList<>();

    Edge[][] edges = this.board.getEdgeMatrix();
    if(row % 2 == 0){
      if(edgeInBounds(row - 1, col)) result.add(edges[row - 1][col]);
      if(edgeInBounds(row, col*2)) result.add(edges[row][col*2]);
      int dy = row < 6 ? 1 : -1;
      if(edgeInBounds(row, col*2 + dy)) result.add(edges[row][col*2 + dy]);
    }else{
      if(edgeInBounds(row, col)) result.add(edges[row][col]);
      if(edgeInBounds(row - 1, col*2)) result.add(edges[row - 1][col*2]);
      int dy = row < 6 ? -1 : 1;
      if(edgeInBounds(row - 1, col*2 + dy)) result.add(edges[row - 1][col*2 + dy]);
    }

    return result;
  }

  private boolean edgeInBounds(int row, int col){
    Edge[][] edges = this.board.getEdgeMatrix();
    return row >= 0 && row < edges.length && col >= 0 && col < edges[row].length;
  }

  private boolean edgeOwnsHouseNear(int row, int col, String playerId) {
    List<Vertex> neighVertices = getEdgeVertices(row, col);
    for(Vertex currVertex : neighVertices){
      if(currVertex.getHouse() != null && playerId.equals(currVertex.getHouse().getOwnerId())) return true;
    }
    return false;
  }

  private List<Vertex> getEdgeVertices(int row, int col){
    Vertex[][] vertices = this.board.getVertexMatrix();
    List<Vertex> result = new ArrayList<>();

    if(row % 2 == 0) {
      int c1 = 0;
      int c2 = 0;
      if(col % 2 == 0){
        c1 = col/2;
        c2 = col/2;
      }else if(row < 6){
        c1 = col/2;
        c2 = col/2 + 1;
      }else{
        c1 = col/2 + 1;
        c2 = col/2;
      }
      if(vertexInBounds(row, c1)) result.add(vertices[row][c1]);
      if(vertexInBounds(row + 1, c2)) result.add(vertices[row + 1][c2]);

    }else{
      if(vertexInBounds(row, col)) result.add(vertices[row][col]);
      if(vertexInBounds(row + 1, col)) result.add(vertices[row + 1][col]);
    }

    return result;
  }

  private boolean vertexInBounds(int row, int col){
    Vertex[][] vertices = this.board.getVertexMatrix();
    return row >= 0 && row < vertices.length && col >= 0 && col < vertices[row].length;
  }

  public Board initBoard(){
    if(this.board != null){
      return this.board;
    }
    Vertex[][] vertices = buildVertexMatrix();
    Edge[][] edges = buildEdgeMatrix();
    Hex[][] hexes = buildHexMatrix();
    this.board = new Board(vertices, edges, hexes);
    return this.board;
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
        hexes[row][col] = new Hex(row, col, resources.get(resourceIndex++));
      }
    }
    assignHexDiceNumbers(hexes);
    return hexes;
  }

  private void assignHexDiceNumbers(Hex[][] hexes) {
    int row = 0;
    int col = 0;
    List<Integer> numbers = new ArrayList<>(HEX_NUMBERS);
    Collections.shuffle(numbers);
    rec(row, col, hexes, numbers);
  }

  private boolean rec(int row, int col, Hex[][] hexes, List<Integer> numbers) {
    if(row == hexes.length){
      return true;
    }
    Hex currHex = hexes[row][col];
    int currRow = row;
    int currCol = col;

    col++;
    if(col == hexes[row].length) {
      col = 0;
      row++;
    }
    if(currHex.getResource().equals(Resource.DESERT)){
      return rec(row, col, hexes, numbers);
    }

    for(int i = 0; i < numbers.size(); i++){
      int currNumber = numbers.get(i);
      if(currNumber == -1) continue;
      if(currNumber == 6 || currNumber == 8){
        if(hasBadNeighbours(hexes, currRow, currCol)) continue;
      }
      numbers.set(i, -1);
      currHex.setDiceNumber(currNumber);
      if(rec(row, col, hexes, numbers)) return true;
      currHex.setDiceNumber(0);
      numbers.set(i, currNumber);
    }
    return false;
  }

  private boolean hasBadNeighbours(Hex[][] hexes, int currRow, int currCol){
    if(currCol > 0){
      int nDiceNumber = hexes[currRow][currCol - 1].getDiceNumber();
      if(nDiceNumber == 6 || nDiceNumber == 8) return true;
    }
    if(currRow > 0){
      if(currCol < hexes[currRow - 1].length){
        int nDiceNumber = hexes[currRow - 1][currCol].getDiceNumber();
        if(nDiceNumber == 6 || nDiceNumber == 8) return true;
      }

      int dx = (hexes[currRow - 1].length < hexes[currRow].length) ? -1 : 1;
      int nRow = currRow - 1;
      int nCol = currCol + dx;
      if(nCol >= 0 && nCol < hexes[nRow].length) {
        int nDiceNumber = hexes[nRow][nCol].getDiceNumber();
        if(nDiceNumber == 6 || nDiceNumber == 8) return true;
      }
    }
    return false;
  }

  private List<Resource> getResourceList(){
    List<Resource> resources = new ArrayList<>();
    for(Map.Entry<Resource, Integer> entry : HEX_RESOURCES.entrySet()){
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
