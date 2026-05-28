package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public abstract class EventAction {
    protected TurnPhase turnPhase;

    public void onStart(GameContext ctx){}

    public void onComplete(GameContext ctx, EventCompletionReason reason,StepMetaData metaData){}

    public boolean validateAction(GameContext ctx, GameStep step){
        System.out.println("OPAAAAAAAAAAAAAAAAA" + this.turnPhase + " " + step.getTurnPhase());
        return this.turnPhase == step.getTurnPhase();
    }
}
