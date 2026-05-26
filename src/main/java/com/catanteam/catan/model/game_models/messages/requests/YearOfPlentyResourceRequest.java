package com.catanteam.catan.model.game_models.messages.requests;

import java.util.List;

import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;

import lombok.Data;

@Data
public class YearOfPlentyResourceRequest {
    private String playerId;
    private int turnId;
    private TurnPhase turnPhase;
    private List<Resource> resources;
}
