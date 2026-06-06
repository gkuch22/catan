package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.board_models.Board;
import com.catanteam.catan.model.board_models.Edge;
import com.catanteam.catan.model.board_models.Road;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.achievements.Achievement;
import com.catanteam.catan.model.game_models.achievements.AchievementType;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement.LongestRoadTriggerType;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.GeneralResponse;

public class RoadBuildingRoadAction extends EventAction {

    public RoadBuildingRoadAction() {
        super(TurnPhase.ROAD_ACTION);
    }

    @Override
    public void onStart(GameContext ctx) {
        GameState state = ctx.getGameState();
        GeneralResponse response = new GeneralResponse(
            "ok",
            EventType.ROAD_TOBE_SETUP.name(),
            state.getCurrentPlayerId(),
            state.getTurnId(),
            TurnPhase.ROAD_ACTION
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", response);
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData data) {
        if (reason == EventCompletionReason.FORCE_END) {
            return;
        }

        String playerId = ctx.getGameState().getCurrentPlayerId();
        int roadCountBefore = countOwnedRoads(ctx.getBoardService().getBoard(), playerId);
        Board board = ctx.getBoardService().buildRoadAtRandomContinuation(playerId);
        ctx.getMessagingTemplate().convertAndSend("/topic/board", board);
        if (countOwnedRoads(board, playerId) > roadCountBefore) {
            ctx.getGameLogService().record(
                "ROAD_BUILT",
                ctx.getGameLogService().playerName(playerId) + " built a road with Road Building",
                playerId
            );
        }
        triggerLongestRoadAchievement(ctx);
    }

    private int countOwnedRoads(Board board, String playerId) {
        if (board == null || playerId == null) {
            return 0;
        }

        int count = 0;
        for (Edge[] edgeRow : board.getEdgeMatrix()) {
            for (Edge edge : edgeRow) {
                Road road = edge.getRoad();
                if (road != null && road.getOwner() != null && playerId.equals(road.getOwner().getId())) {
                    count++;
                }
            }
        }
        return count;
    }

    private void triggerLongestRoadAchievement(GameContext ctx) {
        if (ctx.getAchievemnts() == null) {
            return;
        }

        Achievement achievement = ctx.getAchievemnts().get(AchievementType.LONGEST_ROAD);
        if (achievement == null) {
            return;
        }

        achievement.acheive(new LongestRoadAchievement.LongestRoadData(
            ctx,
            ctx.getGameState().getCurrentPlayerId(),
            LongestRoadTriggerType.ROAD_BUILT,
            -1,
            -1
        ));
    }

    @Override
    public boolean validateAction(GameContext ctx, GameStep step) {
        if (this.getTurnPhase() != step.getTurnPhase()) {
            return false;
        }

        if (!(step.getMetaData() instanceof RoadAction.RoadMetaData data)) {
            return false;
        }

        return ctx.getBoardService().canBuildRoad(
            data.getRoad_row(),
            data.getRoad_col(),
            ctx.getGameState().getCurrentPlayerId()
        );
    }
}
