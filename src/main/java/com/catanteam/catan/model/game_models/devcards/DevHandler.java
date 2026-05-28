package com.catanteam.catan.model.game_models.devcards;

import com.catanteam.catan.model.game_models.GameContext;

public interface DevHandler {
    public static class DevMetaData{}

    public void handleDev(GameContext ctx);
}
