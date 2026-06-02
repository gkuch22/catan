package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Data
@Slf4j
@AllArgsConstructor
public abstract class EventAction {
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActionSyncData{
        private String actionType;
    }


    protected TurnPhase turnPhase;

    public void onStart(GameContext ctx){}

    public void onComplete(GameContext ctx, EventCompletionReason reason,StepMetaData metaData){}

    public boolean validateAction(GameContext ctx, GameStep step){
        log.info("validating event action: expectedPhase={}, requestedPhase={}", this.turnPhase, step.getTurnPhase());
        return this.turnPhase == step.getTurnPhase();
    }

    public ActionSyncData getSyncData(){
        return new ActionSyncData(this.getClass().getSimpleName());
    }
}
