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

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class RoadAction extends EventAction{
    // HouseCoordinates
    private int row;
    private int col;

    public RoadAction(int row, int col){
        super(TurnPhase.ROAD_ACTION);
        this.row = row;
        this.col = col;
    }

    @Data
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class RoadSyncData extends ActionSyncData {
        private int sourceHouseRow;
        private int sourceHouseCol;

        public RoadSyncData(String actionType, int sourceHouseRow, int sourceHouseCol) {
            super(actionType);
            this.sourceHouseRow = sourceHouseRow;
            this.sourceHouseCol = sourceHouseCol;
        }
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @AllArgsConstructor
    public static class RoadMetaData extends StepMetaData{
        private int road_row;
        private int road_col;
    }

    @Override
    public void onStart(GameContext ctx){
        GameState state = ctx.getGameState();
        GeneralResponse response = new GeneralResponse(
            "ok", 
            EventType.ROAD_TOBE_SETUP.name(), 
            state.getCurrentPlayerId(),
            state.getTurnId(),
            TurnPhase.ROAD_ACTION);
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", response);  
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData data){
        if (reason == EventCompletionReason.FORCE_END){
            return;
        }
        
        // Build Random road new passed HouseCoordinates 
        Board board = ctx.getBoardService().buildRoadAtRandomLocationNearVertex(
            this.row,
            this.col,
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
    public boolean validateAction(GameContext ctx, GameStep step){
        log.info("validating road action: expectedPhase={}, requestedPhase={}", this.getTurnPhase(), step.getTurnPhase());
        if (this.getTurnPhase() != step.getTurnPhase()){
            log.error("road action rejected due to phase mismatch: expectedPhase={}, requestedPhase={}", this.getTurnPhase(), step.getTurnPhase());
            return false;
        }

        if (!(step.getMetaData() instanceof RoadMetaData)){
            return false;
        }

        RoadMetaData data = (RoadMetaData)step.getMetaData();
        return ctx.getBoardService().edgeIsNearVertex(
            data.road_row,
            data.road_col,
            this.row,
            this.col
        );
    }

    @Override
    public ActionSyncData getSyncData() {
        return new RoadSyncData(this.getClass().getSimpleName(), this.row, this.col);
    }
}
