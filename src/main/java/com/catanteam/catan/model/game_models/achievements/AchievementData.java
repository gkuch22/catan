package com.catanteam.catan.model.game_models.achievements;

import com.catanteam.catan.model.game_models.GameContext;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AchievementData {
    private GameContext ctx;
    private String playerId;
}
