package com.catanteam.catan.model.game_models.achievements;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public abstract class Achievement {
    protected String playerId;

    public abstract void acheive(AchievementData data);   
}
