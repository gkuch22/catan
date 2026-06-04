package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.board_models.Board;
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

        Board board = ctx.getBoardService().buildRoadAtRandomContinuation(
            ctx.getGameState().getCurrentPlayerId()
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/board", board);
        triggerLongestRoadAchievement(ctx);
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
