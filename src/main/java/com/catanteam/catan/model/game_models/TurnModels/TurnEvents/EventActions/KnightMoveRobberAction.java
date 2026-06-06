package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.KnightMoveRobberActionResponse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

public class KnightMoveRobberAction extends EventAction {
    public static final String TOPIC = "/topic/game/devcard/knight/move-robber";

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class KnightMoveRobberMetaData extends StepMetaData {
        private int row;
        private int col;
    }

    public KnightMoveRobberAction() {
        super(TurnPhase.KNIGHT_MOVE_ROBBER_ACTION);
    }

    @Override
    public void onStart(GameContext ctx) {
        GameState state = ctx.getGameState();
        KnightMoveRobberActionResponse response = new KnightMoveRobberActionResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            EventType.KNIGHT_MOVE_ROBBER_ACTION_STARTED
        );
        ctx.getMessagingTemplate().convertAndSend(TOPIC, response);
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData metaData) {
        if (metaData instanceof KnightMoveRobberMetaData moveData) {
            if (ctx.getBoardService().moveRobber(moveData.getRow(), moveData.getCol())) {
                GameState state = ctx.getGameState();
                ctx.getGameLogService().record(
                    "ROBBER_MOVED",
                    ctx.getGameLogService().playerName(state.getCurrentPlayerId()) + " moved the robber",
                    state.getCurrentPlayerId()
                );
            }
            return;
        }

        ctx.getBoardService().moveRobberToDesertOrFirstAvailable();
    }

    @Override
    public boolean validateAction(GameContext ctx, GameStep step) {
        if (this.turnPhase != step.getTurnPhase()) {
            return false;
        }

        if (!(step.getMetaData() instanceof KnightMoveRobberMetaData moveData)) {
            return false;
        }

        return ctx.getBoardService().canMoveRobberTo(moveData.getRow(), moveData.getCol());
    }
}
