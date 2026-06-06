package com.catanteam.catan.model.game_models;

import java.util.List;

import lombok.Data;

@Data
public class PlayerGameStats {
    private final String id;
    private final String name;
    private final String color;
    private final int visiblePoints;
    private final int victoryPoints;
    private final int totalPoints;
    private final boolean hasLongestRoad;
    private final boolean hasLargestArmy;
    private final int unusedDevCards;
    private final int usedKnights;
    private final int longestRoad;
    private final boolean currentTurn;
    private final List<String> achievements;
}
