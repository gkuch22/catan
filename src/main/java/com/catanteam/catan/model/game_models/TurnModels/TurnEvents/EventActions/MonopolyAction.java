package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import java.util.Map;

import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.messages.responses.EventType;
import com.catanteam.catan.model.game_models.messages.responses.MonopolyActionResponse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MonopolyAction extends EventAction {
    public static final String TOPIC = "/topic/game/devcard/monopoly";

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class MonopolyMetaData extends StepMetaData {
        private Resource resource;
    }

    public MonopolyAction() {
        super(TurnPhase.MONOPOLY_ACTION);
    }

    @Override
    public void onStart(GameContext ctx) {
        GameState state = ctx.getGameState();
        MonopolyActionResponse response = new MonopolyActionResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            EventType.MONOPOLY_ACTION_STARTED
        );
        ctx.getMessagingTemplate().convertAndSend(TOPIC, response);
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData metaData) {
        if (!(metaData instanceof MonopolyMetaData monopolyData) || monopolyData.getResource() == null) {
            return;
        }

        Resource resource = monopolyData.getResource();
        if (resource == Resource.DESERT) {
            return;
        }

        GameState state = ctx.getGameState();
        Player currentPlayer = state.getPlayers().get(state.getCurrentPlayerId());
        if (currentPlayer == null) {
            return;
        }

        int totalTaken = 0;
        for (Map.Entry<String, Player> entry : state.getPlayers().entrySet()) {
            Player player = entry.getValue();
            if (player == null || entry.getKey().equals(currentPlayer.getId())) {
                continue;
            }

            int count = player.getResources().getOrDefault(resource, 0);
            if (count <= 0) {
                continue;
            }

            player.giveResource(resource, -count);
            totalTaken += count;
            ctx.getMessagingTemplate().convertAndSend("/topic/player/" + player.getId() + "/resources", player.getResources());
        }

        if (totalTaken > 0) {
            currentPlayer.giveResource(resource, totalTaken);
            ctx.getGameLogService().record(
                "MONOPOLY",
                currentPlayer.getName() + " took " + totalTaken + " " + formatResource(resource) + " with Monopoly",
                currentPlayer.getId()
            );
        }
        ctx.getMessagingTemplate().convertAndSend("/topic/player/" + currentPlayer.getId() + "/resources", currentPlayer.getResources());
    }

    private String formatResource(Resource resource) {
        return resource.name().toLowerCase();
    }

    @Override
    public boolean validateAction(GameContext ctx, GameStep step){
        StepMetaData data = step.getMetaData();
        
        if (!(data instanceof MonopolyMetaData monopolyData) || monopolyData.getResource() == null) {
            return false;
        }

        log.info("validating monopoly action: expectedPhase={}, requestedPhase={}", this.turnPhase, step.getTurnPhase());
        return this.turnPhase == step.getTurnPhase();
    }

}
