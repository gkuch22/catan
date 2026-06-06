package com.catanteam.catan.model.game_models;

import java.util.HashMap;
import java.util.Map;
import com.catanteam.catan.model.board_models.Resource;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class Shop {
    public static final Map<Resource, Integer> HOUSE_PRICE = new HashMap<>(Map.of(
        Resource.WOOD,  1,
        Resource.BRICK, 1,
        Resource.SHEEP, 1,
        Resource.WHEAT, 1
    ));

    public static final Map<Resource, Integer> ROAD_PRICE = new HashMap<>(Map.of(
        Resource.WOOD,  1,
        Resource.BRICK, 1
    ));

    public static final Map<Resource, Integer> UPGRADE_PRICE = new HashMap<>(Map.of(
        Resource.WHEAT, 2,
        Resource.STONE, 3
    ));

    public static final Map<Resource, Integer> DEVCARD_PRICE = new HashMap<>(Map.of(
        Resource.WHEAT, 1,
        Resource.STONE, 1,
        Resource.SHEEP, 1
    ));
}
