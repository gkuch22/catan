package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.messages.responses.DropCardsActionResponse;
import com.catanteam.catan.model.game_models.messages.responses.EventType;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

public class DropCardsAction extends EventAction {
    public static final String TOPIC = "/topic/game/drop-cards";
    private final Map<String, List<Resource>> selectedResourcesByPlayer = new ConcurrentHashMap<>();
    private List<String> eligiblePlayerIds = List.of();

    @Data
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class DropCardsSyncData extends ActionSyncData {
        private List<String> eligiblePlayerIds;
        private List<String> submittedPlayerIds;

        public DropCardsSyncData(String actionType, List<String> eligiblePlayerIds, List<String> submittedPlayerIds) {
            super(actionType);
            this.eligiblePlayerIds = eligiblePlayerIds;
            this.submittedPlayerIds = submittedPlayerIds;
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class DropCardsMetaData extends StepMetaData {
        private String playerId;
        private List<Resource> resources;
    }

    public DropCardsAction() {
        super(TurnPhase.DROP_CARDS_ACTION);
    }

    @Override
    public void onStart(GameContext ctx) {
        eligiblePlayerIds = ctx.getBoardService().getPlayerIdsWithAtLeastResourceCards(8);
        if (eligiblePlayerIds.isEmpty()) {
            ctx.getTurnEvent().endAction(new GameStep(TurnPhase.DROP_CARDS_ACTION, null));
            return;
        }

        GameState state = ctx.getGameState();
        DropCardsActionResponse response = new DropCardsActionResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            EventType.DROP_CARDS_ACTION_STARTED,
            eligiblePlayerIds
        );
        ctx.getMessagingTemplate().convertAndSend(TOPIC, response);
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData metaData) {
        ctx.getBoardService().dropHalfOfLargeHands(selectedResourcesByPlayer);
    }

    @Override
    public boolean validateAction(GameContext ctx, GameStep step) {
        if (this.turnPhase != step.getTurnPhase()) {
            return false;
        }

        StepMetaData metaData = step.getMetaData();
        if (metaData == null) {
            return allEligiblePlayersSubmitted();
        }

        if (!(metaData instanceof DropCardsMetaData dropData)) {
            return false;
        }

        if (eligiblePlayerIds.isEmpty()) {
            eligiblePlayerIds = ctx.getBoardService().getPlayerIdsWithAtLeastResourceCards(8);
        }

        String playerId = dropData.getPlayerId();
        List<Resource> resources = dropData.getResources();
        if (playerId == null
            || !eligiblePlayerIds.contains(playerId)
            || selectedResourcesByPlayer.containsKey(playerId)
            || !ctx.getBoardService().dropSelectedResourcesFromPlayer(playerId, resources)) {
            return false;
        }

        selectedResourcesByPlayer.put(playerId, List.copyOf(resources));
        return allEligiblePlayersSubmitted();
    }

    public boolean allEligiblePlayersSubmitted() {
        return eligiblePlayerIds.stream().allMatch(selectedResourcesByPlayer::containsKey);
    }

    @Override
    public ActionSyncData getSyncData() {
        return new DropCardsSyncData(
            this.getClass().getSimpleName(),
            List.copyOf(eligiblePlayerIds),
            List.copyOf(selectedResourcesByPlayer.keySet())
        );
    }
}
