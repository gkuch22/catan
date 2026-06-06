package com.catanteam.catan.model.game_models.achievements;

import com.catanteam.catan.model.board_models.Board;
import com.catanteam.catan.model.board_models.Edge;
import com.catanteam.catan.model.board_models.House;
import com.catanteam.catan.model.board_models.Vertex;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LongestRoadAchievement extends Achievement {
    private static int MIN_ROAD_LENGTH = 5;

    public static enum LongestRoadTriggerType{
        ROAD_BUILT,
        HOUSE_BUILT
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class LongestRoadData extends AchievementData{
        private LongestRoadTriggerType type;
        private int row;
        private int col;

        public LongestRoadData(
            GameContext ctx,
            String playerId,
            LongestRoadTriggerType type,
            int row,
            int col
        ){
            super(ctx,playerId);
            this.type = type;
            this.row = row;
            this.col = col;
        }   
    }

    private int longestRoad;

    public LongestRoadAchievement(){
        super(null);
        longestRoad = 0;
    }

    @Override
    public void acheive(AchievementData data){
        if(!(data instanceof LongestRoadData)){
            return;
        }
        LongestRoadData lData = (LongestRoadData)data;


        GameContext ctx = data.getCtx();
        String currentPlayerId = data.getPlayerId();

        Player currentPlayer = ctx.getGameState().getPlayers().get(currentPlayerId);
        if(currentPlayer == null || ctx.getBoardService().getBoard() == null){
            return;
        }

        if(lData.type == LongestRoadTriggerType.ROAD_BUILT){
            int currentLongestRoad = findLongestRoad(ctx.getBoardService().getBoard(), currentPlayerId);
            currentPlayer.setLongestRoad(currentLongestRoad);

            if(currentLongestRoad >= MIN_ROAD_LENGTH
                && currentLongestRoad > this.longestRoad
            ){
                if(currentPlayerId.equals(this.playerId)){
                    this.longestRoad = currentLongestRoad;
                }else{
                    assignLongestRoad(ctx, currentPlayerId, currentLongestRoad);
                }
            }
            return;
        }

        if(lData.type == LongestRoadTriggerType.HOUSE_BUILT){
            recomputeLongestRoadOwner(ctx);
        }
    }

    private void recomputeLongestRoadOwner(GameContext ctx){
        String bestPlayerId = null;
        int bestRoad = 0;
        int bestRoadCount = 0;
        Map<String, Player> players = ctx.getGameState().getPlayers();
        Board board = ctx.getBoardService().getBoard();

        for(Player player : players.values()){
            int playerLongestRoad = findLongestRoad(board, player.getId());
            player.setLongestRoad(playerLongestRoad);

            if(playerLongestRoad > bestRoad){
                bestPlayerId = player.getId();
                bestRoad = playerLongestRoad;
                bestRoadCount = 1;
            }else if(playerLongestRoad == bestRoad && playerLongestRoad >= MIN_ROAD_LENGTH){
                bestRoadCount++;
                if(player.getId().equals(this.playerId)){
                    bestPlayerId = player.getId();
                }
            }
        }

        if(bestPlayerId==null) return;

        if(bestRoad < MIN_ROAD_LENGTH || (bestRoadCount > 1 && !bestPlayerId.equals(this.playerId))){
            clearLongestRoad(ctx);
            return;
        }

        if(!bestPlayerId.equals(this.playerId) || bestRoad != this.longestRoad){
            assignLongestRoad(ctx, bestPlayerId, bestRoad);
        }
    }

    private void assignLongestRoad(GameContext ctx, String newPlayerId, int newLongestRoad){
        if(newPlayerId.equals(this.playerId)){
            this.longestRoad = newLongestRoad;
            return;
        }

        Player previousPlayer = getCurrentLongestRoadPlayer(ctx);
        if(previousPlayer != null){
            previousPlayer.incPoints(-2);
            previousPlayer.setHasLongesRoad(false);
        }

        Player newPlayer = ctx.getGameState().getPlayers().get(newPlayerId);
        if(newPlayer == null){
            return;
        }

        this.playerId = newPlayerId;
        this.longestRoad = newLongestRoad;
        newPlayer.incPoints(2);
        newPlayer.setHasLongesRoad(true);

        log.info("Player with Longest Road {}: {}", this.longestRoad, newPlayer.getName());
    }

    private void clearLongestRoad(GameContext ctx){
        Player previousPlayer = getCurrentLongestRoadPlayer(ctx);
        if(previousPlayer != null){
            previousPlayer.incPoints(-2);
            previousPlayer.setHasLongesRoad(false);
        }
        this.playerId = null;
        this.longestRoad = 0;
    }

    private Player getCurrentLongestRoadPlayer(GameContext ctx){
        if(this.playerId == null){
            return null;
        }
        return ctx.getGameState().getPlayers().get(this.playerId);
    }

    private int findLongestRoad(Board board, String playerId){
        int best = 0;
        Edge[][] edges = board.getEdgeMatrix();

        for(Edge[] edgeRow : edges){
            for(Edge edge : edgeRow){
                if(!isPlayerRoad(edge, playerId)){
                    continue;
                }

                Set<String> usedEdges = new HashSet<>();
                usedEdges.add(edgeKey(edge));
                for(Vertex vertex : getEdgeVertices(board, edge.getRow(), edge.getCol())){
                    best = Math.max(best, 1 + dfsLongestRoad(board, vertex, playerId, usedEdges));
                }
            }
        }

        return best;
    }

    private int dfsLongestRoad(Board board, Vertex vertex, String playerId, Set<String> usedEdges){
        if(isBlockedByOtherPlayer(vertex, playerId)){
            return 0;
        }

        int best = 0;
        for(Edge edge : getVertexEdges(board, vertex.getRow(), vertex.getCol())){
            if(!isPlayerRoad(edge, playerId)){
                continue;
            }

            String key = edgeKey(edge);
            if(usedEdges.contains(key)){
                continue;
            }

            usedEdges.add(key);
            Vertex nextVertex = getOtherVertex(board, edge, vertex);
            best = Math.max(best, 1 + dfsLongestRoad(board, nextVertex, playerId, usedEdges));
            usedEdges.remove(key);
        }
        return best;
    }

    private boolean isPlayerRoad(Edge edge, String playerId){
        return edge.getRoad() != null
            && edge.getRoad().getOwner() != null
            && playerId.equals(edge.getRoad().getOwner().getId());
    }

    private boolean isBlockedByOtherPlayer(Vertex vertex, String playerId){
        House house = vertex.getHouse();
        return house != null
            && house.getOwner() != null
            && !playerId.equals(house.getOwner().getId());
    }

    private Vertex getOtherVertex(Board board, Edge edge, Vertex vertex){
        for(Vertex edgeVertex : getEdgeVertices(board, edge.getRow(), edge.getCol())){
            if(edgeVertex.getRow() != vertex.getRow() || edgeVertex.getCol() != vertex.getCol()){
                return edgeVertex;
            }
        }
        return vertex;
    }

    private List<Edge> getVertexEdges(Board board, int row, int col){
        List<Edge> result = new ArrayList<>();
        Edge[][] edges = board.getEdgeMatrix();

        if(row % 2 == 0){
            if(edgeInBounds(board, row - 1, col)) result.add(edges[row - 1][col]);
            if(edgeInBounds(board, row, col * 2)) result.add(edges[row][col * 2]);
            int dy = row < 6 ? 1 : -1;
            if(edgeInBounds(board, row, col * 2 + dy)) result.add(edges[row][col * 2 + dy]);
        }else{
            if(edgeInBounds(board, row, col)) result.add(edges[row][col]);
            if(edgeInBounds(board, row - 1, col * 2)) result.add(edges[row - 1][col * 2]);
            int dy = row < 6 ? -1 : 1;
            if(edgeInBounds(board, row - 1, col * 2 + dy)) result.add(edges[row - 1][col * 2 + dy]);
        }

        return result;
    }

    private List<Vertex> getEdgeVertices(Board board, int row, int col){
        List<Vertex> result = new ArrayList<>();
        Vertex[][] vertices = board.getVertexMatrix();

        if(row % 2 == 0) {
            int c1 = 0;
            int c2 = 0;
            if(col % 2 == 0){
                c1 = col / 2;
                c2 = col / 2;
            }else if(row < 6){
                c1 = col / 2;
                c2 = col / 2 + 1;
            }else{
                c1 = col / 2 + 1;
                c2 = col / 2;
            }
            if(vertexInBounds(board, row, c1)) result.add(vertices[row][c1]);
            if(vertexInBounds(board, row + 1, c2)) result.add(vertices[row + 1][c2]);
        }else{
            if(vertexInBounds(board, row, col)) result.add(vertices[row][col]);
            if(vertexInBounds(board, row + 1, col)) result.add(vertices[row + 1][col]);
        }

        return result;
    }

    private boolean edgeInBounds(Board board, int row, int col){
        Edge[][] edges = board.getEdgeMatrix();
        return row >= 0 && row < edges.length && col >= 0 && col < edges[row].length;
    }

    private boolean vertexInBounds(Board board, int row, int col){
        Vertex[][] vertices = board.getVertexMatrix();
        return row >= 0 && row < vertices.length && col >= 0 && col < vertices[row].length;
    }

    private String edgeKey(Edge edge){
        return edge.getRow() + ":" + edge.getCol();
    }
}
