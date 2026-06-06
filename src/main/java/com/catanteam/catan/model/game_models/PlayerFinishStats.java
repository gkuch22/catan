package com.catanteam.catan.model.game_models;


import lombok.Data;

@Data
public class PlayerFinishStats {
    private final String id;
    private final String name;
    private final String color;
    private final int visiblePoints;
    private final int victoryPoints;
    private final int totalPoints;
    private final boolean hasLongestRoad;
    private final boolean hasLargestArmy;
}
