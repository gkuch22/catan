package com.catanteam.catan.model.game_models.TurnModels.TurnEvents.Hooks;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventCompletionReason;

public interface EventHooks<T> {
    default void onStart(GameContext ctx, T payload) {
    }

    default void onComplete(GameContext ctx, T payload, EventCompletionReason reason) {
    }

    static <T> EventHooks<T> emptyHook() {
        return new EventHooks<T>() {
        };
    }
}
