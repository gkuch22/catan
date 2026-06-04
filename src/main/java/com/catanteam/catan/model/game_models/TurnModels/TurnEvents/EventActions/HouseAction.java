package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import java.util.ArrayList;
import java.util.List;

import com.catanteam.catan.model.board_models.Board;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.achievements.Achievement;
import com.catanteam.catan.model.game_models.achievements.AchievementType;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement;
import com.catanteam.catan.model.game_models.achievements.LongestRoadAchievement.LongestRoadTriggerType;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.HouseActionResponse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;

public class HouseAction  extends EventAction{
    private boolean distResources;

    public HouseAction(boolean distResources){
        super(TurnPhase.HOUSE_ACTION);
        this.distResources = distResources;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @AllArgsConstructor
    public static class HouseMetaData extends StepMetaData{
        private int row;
        private int col;
    }

    @Data
    @AllArgsConstructor
    public static class RandomHouseData{
        private Board board;
        private int row;
        private int col;
    }


    @Override
    public void onStart(GameContext ctx){
        // Send message to tonify about Action  
        GameState state = ctx.getGameState();
        HouseActionResponse response = new HouseActionResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            EventType.HOUSE_TOBE_SETUP
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", response);  
    }

    private TurnEvent prepareRoadEvent(GameContext ctx,int row,int col){
        List<EventAction> actions = new ArrayList<>();
        actions.add(new RoadAction(row,col));
        TurnEvent event = new TurnEvent(30000, actions, ctx);
        return event;
    }

    private void distResourcesAroundHouse(GameContext ctx, int row, int col){
        ctx.getBoardService().distributeResourcesAroundHouse(
            row,
            col,
            ctx.getGameState().getCurrentPlayerId()
        );
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData data){
        if (reason == EventCompletionReason.FORCE_END){
            HouseMetaData casted_data = (HouseMetaData)data;
            
            TurnEvent roadEvent = this.prepareRoadEvent(ctx,casted_data.row,casted_data.col);        
            ctx.getGameState().getCurrentTurn().insertTurnEvent(1, roadEvent);
            
            if(this.distResources){
                this.distResourcesAroundHouse(ctx,casted_data.row,casted_data.col);
            }
            
            return;
        }

        // randomly put House Somethere
        RandomHouseData radnomHouse = ctx.getBoardService().buildHouseAtRandomLocation(ctx.getGameState().getCurrentPlayerId());
        triggerLongestRoadAchievement(ctx, radnomHouse.getRow(), radnomHouse.getCol());

        TurnEvent roadEvent = this.prepareRoadEvent(ctx,radnomHouse.getRow(),radnomHouse.getCol());        
        ctx.getGameState().getCurrentTurn().insertTurnEvent(1, roadEvent);

        ctx.getMessagingTemplate().convertAndSend("/topic/board", radnomHouse.getBoard());

        if(!this.distResources){
            return;
        }
        // Logic to distribute resources
        this.distResourcesAroundHouse(ctx,radnomHouse.row,radnomHouse.col);

    }

    private void triggerLongestRoadAchievement(GameContext ctx, int row, int col) {
        if (row < 0 || col < 0 || ctx.getAchievemnts() == null) {
            return;
        }

        Achievement achievement = ctx.getAchievemnts().get(AchievementType.LONGEST_ROAD);
        if (achievement == null) {
            return;
        }

        achievement.acheive(new LongestRoadAchievement.LongestRoadData(
            ctx,
            ctx.getGameState().getCurrentPlayerId(),
            LongestRoadTriggerType.HOUSE_BUILT,
            row,
            col
        ));
    }

    // @Override
    // public boolean validateAction(GameContext ctx, GameStep step){
    //     return step.getActionExpectedPhase() == this.getTurnPhase();
    // }
}
