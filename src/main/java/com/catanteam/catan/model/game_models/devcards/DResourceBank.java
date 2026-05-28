package com.catanteam.catan.model.game_models.devcards;

import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

@Slf4j
public class DResourceBank<T> {

  private final Map<T, Integer> resources;

  public DResourceBank(Map<T, Integer> initialResources) {
    this.resources = new HashMap<>(initialResources);
  }

  public boolean hasEnough(T resource, int count){
    return resources.get(resource) >= count;
  }

  public int get(T resource){
    return resources.get(resource);
  }

  public void takeResource(T resource, int count){
    if(resources.get(resource) < count){
      log.error("tried taking more resource then it is in bank");
      return;
    }
    resources.put(resource, resources.get(resource) - count);
  }

  @Override
  public String toString() {
    return resources.toString();
  }
}
