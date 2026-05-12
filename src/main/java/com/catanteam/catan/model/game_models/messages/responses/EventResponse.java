package com.catanteam.catan.model.game_models.messages.responses;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.game_models.GameEventType;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventType;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;


@Data
@EqualsAndHashCode(callSuper = true)
public class EventResponse extends GeneralResponse{
    private EventType eventType;
    private TurnPhase turnPhase;

    public EventResponse(String status, String nextPlayerId, int newTurnId, EventType eventType, TurnPhase turnPhase) {
        super(status, GameEventType.EVENT_HAPPENED.getValue(),nextPlayerId,newTurnId);
        this.eventType = eventType;
        this.turnPhase = turnPhase;
    }
}
