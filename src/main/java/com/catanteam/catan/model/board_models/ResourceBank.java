package com.catanteam.catan.model.board_models;


import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

@Slf4j
public class ResourceBank {

  private final Map<Resource, Integer> resources;

  public ResourceBank(Map<Resource, Integer> initialResources) {
    this.resources = new HashMap<>(initialResources);
  }

  public boolean hasEnough(Resource resource, int count){
    return resources.get(resource) >= count;
  }

  public int get(Resource resource){
    return resources.get(resource);
  }

  public Map<Resource, Integer> getResources() {
    return new HashMap<>(resources);
  }

  public void addResource(Resource resource, int count){
    resources.put(resource, resources.get(resource) + count);
  }

  public void takeResource(Resource resource, int count){
    if(resources.get(resource) < count){
      log.error("tried taking more resource then it is in bank");
      return;
    }
    resources.put(resource, resources.get(resource) - count);
  } 

  public void giveResources(Map<Resource,Integer> resources){
    for(Resource r : resources.keySet()){
      this.giveResource(r, resources.get(r));
    }
  }

  public void giveResource(Resource resource, int count){
    resources.put(resource, resources.getOrDefault(resource, 0) + count);
  }

  @Override
  public String toString() {
    return resources.toString();
  }
}
