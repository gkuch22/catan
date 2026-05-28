package com.catanteam.catan.model.LobbyModels.LobbyMessages.requests;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class GeneralMessage {
    private String playerId;
    private int turnId;
    private TurnPhase turnPhase;
}
