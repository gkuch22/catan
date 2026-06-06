package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import java.util.List;
import java.util.Random;

import com.catanteam.catan.model.board_models.Hex;
import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.board_models.Robber;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.KnightTakeResourceActionResponse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

public class KnightTakeResourceAction extends EventAction {
    public static final String PLAYER_TOPIC_SUFFIX = "/devcard/knight/take-resource";
    private List<String> targetPlayerIds = List.of();

    @Data
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class KnightTakeResourceSyncData extends ActionSyncData {
        private List<String> targetPlayerIds;

        public KnightTakeResourceSyncData(String actionType, List<String> targetPlayerIds) {
            super(actionType);
            this.targetPlayerIds = targetPlayerIds;
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class KnightTakeResourceMetaData extends StepMetaData {
        private String targetPlayerId;
    }

    public KnightTakeResourceAction() {
        super(TurnPhase.KNIGHT_TAKE_RESOURCE_ACTION);
    }

    @Override
    public void onStart(GameContext ctx) {
        Hex robberHex = getRobberHex(ctx);
        if (robberHex == null || robberHex.getResource() == Resource.DESERT) {
            ctx.getTurnEvent().endAction(new GameStep(TurnPhase.KNIGHT_TAKE_RESOURCE_ACTION, null));
            return;
        }

        targetPlayerIds = getTargetPlayerIds(ctx);
        if (targetPlayerIds.size() == 1) {
            ctx.getTurnEvent().endAction(
                new GameStep(
                    TurnPhase.KNIGHT_TAKE_RESOURCE_ACTION,
                    new KnightTakeResourceMetaData(targetPlayerIds.getFirst())
                )
            );
            return;
        }

        if (targetPlayerIds.isEmpty()) {
            ctx.getTurnEvent().endAction(new GameStep(TurnPhase.KNIGHT_TAKE_RESOURCE_ACTION, null));
            return;
        }

        GameState state = ctx.getGameState();
        KnightTakeResourceActionResponse response = new KnightTakeResourceActionResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            EventType.KNIGHT_TAKE_RESOURCE_ACTION_STARTED,
            targetPlayerIds
        );
        ctx.getMessagingTemplate().convertAndSend(
            "/topic/player/" + state.getCurrentPlayerId() + PLAYER_TOPIC_SUFFIX,
            response
        );
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData metaData) {
        Hex robberHex = getRobberHex(ctx);
        if (robberHex == null || robberHex.getResource() == Resource.DESERT) {
            return;
        }

        List<String> targetPlayerIds = getTargetPlayerIds(ctx);
        if (targetPlayerIds.isEmpty()) {
            return;
        }

        String targetPlayerId = null;
        if (metaData instanceof KnightTakeResourceMetaData takeData) {
            targetPlayerId = takeData.getTargetPlayerId();
        }

        if (targetPlayerId == null || !targetPlayerIds.contains(targetPlayerId)) {
            targetPlayerId = targetPlayerIds.get(new Random().nextInt(targetPlayerIds.size()));
        }

        boolean stolen = ctx.getBoardService().stealRandomResourceFromPlayer(
            targetPlayerId,
            ctx.getGameState().getCurrentPlayerId()
        );
        if (stolen) {
            String currentPlayerId = ctx.getGameState().getCurrentPlayerId();
            ctx.getGameLogService().record(
                "ROBBER_STEAL",
                ctx.getGameLogService().playerName(currentPlayerId)
                    + " stole 1 resource from "
                    + ctx.getGameLogService().playerName(targetPlayerId),
                currentPlayerId
            );
        }
    }

    @Override
    public boolean validateAction(GameContext ctx, GameStep step) {
        if (this.turnPhase != step.getTurnPhase()) {
            return false;
        }

        StepMetaData metaData = step.getMetaData();
        if (metaData == null) {
            return true;
        }

        if (!(metaData instanceof KnightTakeResourceMetaData takeData)) {
            return false;
        }

        return getTargetPlayerIds(ctx).contains(takeData.getTargetPlayerId());
    }

    private Hex getRobberHex(GameContext ctx) {
        Robber robber = ctx.getBoardService().getRobber();
        if (robber == null) {
            return null;
        }

        return ctx.getBoardService().getHexAt(robber.getRow(), robber.getCol());
    }

    private List<String> getTargetPlayerIds(GameContext ctx) {
        Robber robber = ctx.getBoardService().getRobber();
        if (robber == null) {
            return List.of();
        }

        return ctx.getBoardService().getOtherHouseOwnerIdsAroundHex(
            robber.getRow(),
            robber.getCol(),
            ctx.getGameState().getCurrentPlayerId()
        );
    }

    @Override
    public ActionSyncData getSyncData() {
        return new KnightTakeResourceSyncData(
            this.getClass().getSimpleName(),
            List.copyOf(targetPlayerIds)
        );
    }
}
