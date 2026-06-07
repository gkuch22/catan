package com.catanteam.catan;

import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.board_models.Edge;
import com.catanteam.catan.model.board_models.House;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.service.BoardService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class BuildingBankBoardServiceTest {

  @Test
  void playerCannotBuildSettlementWhenNoSettlementsRemain() {
    Player player = new Player("Player 1", "p1", Color.RED);
    BoardService boardService = boardServiceFor(player);

    player.getBuildingBank().setHouses(0);

    assertFalse(boardService.canBuildHouse(0, 0, player.getId()));
  }

  @Test
  void playerCannotUpgradeSettlementWhenNoUpgradesRemain() {
    Player player = new Player("Player 1", "p1", Color.RED);
    BoardService boardService = boardServiceFor(player);
    boardService.getBoard().getVertexAt(0, 0)
        .setHouse(new House(0, 0, player, House.HouseType.SMALL));

    assertTrue(boardService.canUpgradeHouse(0, 0, player.getId()));

    player.getBuildingBank().setUpgrades(0);

    assertFalse(boardService.canUpgradeHouse(0, 0, player.getId()));
  }

  @Test
  void playerCannotBuildRoadWhenNoRoadsRemain() {
    Player player = new Player("Player 1", "p1", Color.RED);
    BoardService boardService = boardServiceFor(player);
    boardService.getBoard().getVertexAt(0, 0)
        .setHouse(new House(0, 0, player, House.HouseType.SMALL));
    Edge adjacentEdge = firstEdgeNearVertex(boardService, 0, 0);

    assertTrue(boardService.canBuildRoad(adjacentEdge.getRow(), adjacentEdge.getCol(), player.getId()));

    player.getBuildingBank().setRoads(0);

    assertFalse(boardService.canBuildRoad(adjacentEdge.getRow(), adjacentEdge.getCol(), player.getId()));
  }

  private static BoardService boardServiceFor(Player player) {
    GameState gameState = new GameState(Map.of(player.getId(), player), List.of(player.getId()));
    gameState.setCurrentPlayerIndex(0);
    BoardService boardService = new BoardService(mock(SimpMessagingTemplate.class), gameState);
    boardService.initBoard();
    return boardService;
  }

  private static Edge firstEdgeNearVertex(BoardService boardService, int vertexRow, int vertexCol) {
    for (Edge[] edgeRow : boardService.getBoard().getEdgeMatrix()) {
      for (Edge edge : edgeRow) {
        if (boardService.edgeIsNearVertex(edge.getRow(), edge.getCol(), vertexRow, vertexCol)) {
          return edge;
        }
      }
    }
    throw new IllegalStateException("no adjacent edge found");
  }
}
