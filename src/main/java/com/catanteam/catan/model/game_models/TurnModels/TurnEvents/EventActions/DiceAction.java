package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.TurnModels.TurnState;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StepMetaData;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.TurnEvent;
import com.catanteam.catan.model.game_models.messages.responses.DiceResponse;
import com.catanteam.catan.model.game_models.messages.responses.EventType;

public class DiceAction extends EventAction{
    private static final long DROP_CARDS_DURATION_MS = 30_000L;
    private static final long MOVE_ROBBER_DURATION_MS = 30_000L;
    private static final long TAKE_RESOURCE_DURATION_MS = 30_000L;

    public DiceAction(){
        super(TurnPhase.DICE_ACTION);
    }

    @Override
    public void onStart(GameContext ctx){
        GameState state = ctx.getGameState();
        DiceResponse response = new DiceResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            EventType.DICE_TOBE_ROLLED,
            0,
            0,
            state.getCurrentColor()
        );
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", response);
    }

    @Override
    public void onComplete(GameContext ctx, EventCompletionReason reason, StepMetaData data){
        GameState state = ctx.getGameState();
        int firstDie = rollDice();
        int secondDie = rollDice();
        DiceResponse response = new DiceResponse(
            "ok",
            state.getCurrentPlayerId(),
            state.getTurnId(),
            EventType.DICE_ROLLED,
            firstDie,
            secondDie,
            state.getCurrentColor()
        );
        state.setLastDiceRoll(new GameState.DiceRoll(
            firstDie,
            secondDie,
            response.getTotal(),
            state.getCurrentColor()
        ));
        ctx.getMessagingTemplate().convertAndSend("/topic/game/event", response);
        ctx.getGameLogService().record(
            "DICE_ROLLED",
            ctx.getGameLogService().playerName(state.getCurrentPlayerId())
                + " rolled " + firstDie + " + " + secondDie + " = " + response.getTotal(),
            state.getCurrentPlayerId()
        );

        int total = firstDie + secondDie;
        if (total == 7) {
            insertRobberEvents(ctx);
            return;
        }

        ctx.getBoardService().distributeResources(total);
    }

    private void insertRobberEvents(GameContext ctx) {
        TurnState currentTurn = ctx.getGameState().getCurrentTurn();
        if (currentTurn == null || currentTurn.getTurnEvents() == null) {
            return;
        }

        int insertIndex = currentTurn.getCurrentEventIndex() + 1;
        currentTurn.insertTurnEvent(insertIndex++, new TurnEvent(
            DROP_CARDS_DURATION_MS,
            List.of(new DropCardsAction()),
            newChildContext(ctx)
        ));
        currentTurn.insertTurnEvent(insertIndex++, new TurnEvent(
            MOVE_ROBBER_DURATION_MS,
            List.of(new KnightMoveRobberAction()),
            newChildContext(ctx)
        ));
        currentTurn.insertTurnEvent(insertIndex, new TurnEvent(
            TAKE_RESOURCE_DURATION_MS,
            List.of(new KnightTakeResourceAction()),
            newChildContext(ctx)
        ));
    }

    private GameContext newChildContext(GameContext ctx) {
        return new GameContext(
            ctx.getGameState(),
            ctx.getMessagingTemplate(),
            ctx.getBoardService(),
            ctx.getGameLogService(),
            ctx.getAchievemnts(),
            ctx.getCommandSink()
        );
    }

    protected int rollDice() {
        return ThreadLocalRandom.current().nextInt(1, 7);
    }
}
