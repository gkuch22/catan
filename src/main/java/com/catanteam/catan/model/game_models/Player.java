package com.catanteam.catan.model.game_models;
import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.board_models.Resource;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class Player {
  private final String name;
  private final String id;
  private final Color color;

  private Map<Resource, Integer> resources = new HashMap<>(Map.of(
      Resource.WOOD, 0,
      Resource.WHEAT, 0,
      Resource.SHEEP, 0,
      Resource.STONE, 0,
      Resource.BRICK, 0
  ));

  public void giveResource(Resource resource, int count){
    resources.put(resource, resources.get(resource) + count);
  }

}