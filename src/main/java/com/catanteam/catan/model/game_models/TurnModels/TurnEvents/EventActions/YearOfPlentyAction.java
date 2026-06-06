package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import java.util.List;

import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.YearOfPlentyActionResponse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

public class YearOfPlentyAction extends EventAction {
    public static final String PLAYER_TOPIC_SUFFIX = "/devcard/yearofplenty";

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class YearOfPlentyMetaData extends StepMetaData {
        private List<Resource> resources;
    }

    public YearOfPlentyAction() {
        super(TurnPhase.YEAR_OF_PLENTY_ACTION);
    }

    @Override
    public void onStart(GameContext ctx) {
        GameState state = ctx.getGameState();
        YearOfPlentyActionResponse response = new YearOfPlentyActionResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            EventType.YEAR_OF_PLENTY_ACTION_STARTED
        );
        ctx.getMessagingTemplate().convertAndSend(
            "/topic/player/" + state.getCurrentPlayerId() + PLAYER_TOPIC_SUFFIX,
            response
        );
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData metaData) {
        String playerId = ctx.getGameState().getCurrentPlayerId();
        if (reason == EventCompletionReason.NATURAL_END) {
            int gainedCount = ctx.getBoardService().takeRandomResourcesFromBankForPlayer(playerId, 2);
            logYearOfPlenty(ctx, playerId, gainedCount);
            return;
        }

        if (!(metaData instanceof YearOfPlentyMetaData yearOfPlentyData)) {
            return;
        }

        int gainedCount = ctx.getBoardService().takeResourcesFromBankForPlayer(
            playerId,
            yearOfPlentyData.getResources()
        );
        logYearOfPlenty(ctx, playerId, gainedCount);
    }

    private void logYearOfPlenty(GameContext ctx, String playerId, int gainedCount) {
        if (gainedCount <= 0) {
            return;
        }

        ctx.getGameLogService().record(
            "YEAR_OF_PLENTY",
            ctx.getGameLogService().playerName(playerId) + " gained " + gainedCount + " resources from Year of Plenty",
            playerId
        );
    }

    @Override
    public boolean validateAction(GameContext ctx, GameStep step) {
        if (this.turnPhase != step.getTurnPhase()) {
            return false;
        }

        if (!(step.getMetaData() instanceof YearOfPlentyMetaData yearOfPlentyData)) {
            return false;
        }

        return ctx.getBoardService().canTakeResourcesFromBank(yearOfPlentyData.getResources());
    }
}
