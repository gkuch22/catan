package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class GameStep {
    private TurnPhase turnPhase;
    private StepMetaData metaData;
}
