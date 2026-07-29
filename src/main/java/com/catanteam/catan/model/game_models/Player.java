package com.catanteam.catan.model.game_models;
import com.catanteam.catan.model.board_models.Color;
import com.catanteam.catan.model.board_models.Resource;
import com.catanteam.catan.model.game_models.devcards.DevCard;
import com.catanteam.catan.model.game_models.devcards.OwnedDevCard;

import lombok.Data;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@Data
public class Player {
  private final String name;
  private final String id;
  private final AtomicInteger points;
  private final AtomicInteger victoryPoints;
  private final AtomicInteger knightsUsed;
  private final Color color;
  private int lastDevCardUseTurnId = -1;
  private int longestRoad;
  private boolean hasLongesRoad;
  private boolean hasLargestArmy;
  private final BuildingBank buildingBank;

  public Player(String name, String id, Color color){
    this.name = name;
    this.id = id;
    this.color = color;
    this.points = new AtomicInteger(0);
    this.victoryPoints = new AtomicInteger(0);
    this.knightsUsed = new AtomicInteger(0);
    this.longestRoad = 0;
    this.hasLargestArmy = false;
    this.hasLongesRoad = false;
    this.buildingBank = new BuildingBank();
    initializeDevCards();
  }

  private Map<Resource, Integer> resources = new HashMap<>(Map.of(
      Resource.WOOD, 10,
      Resource.WHEAT, 10,
      Resource.SHEEP, 10,
      Resource.STONE, 10,
      Resource.BRICK, 10
  ));

  private final Map<DevCard, List<OwnedDevCard>> devCardInventory = emptyDevCardInventory();

  private static final int STARTING_DEV_CARD_COUNT = 3;

  private void initializeDevCards() {
    for (DevCard devCard : DevCard.values()) {
      giveDevCard(devCard, STARTING_DEV_CARD_COUNT);
      if (devCard == DevCard.VICTORY_POINT) {
        this.victoryPoints.addAndGet(STARTING_DEV_CARD_COUNT);
      }
    }
  }

  public boolean hasResources(Map<Resource,Integer> resources){
    for(Resource r : resources.keySet()){
      int curCount = this.resources.get(r);
      if(curCount<resources.get(r)){
        return false;
      }
    }
    return true;
  }

  public void dropResources(Map<Resource,Integer> resources){
    for(Resource r : resources.keySet()){
      int curCount = this.resources.get(r);
      if(curCount>=resources.get(r)){
        this.resources.put(r, curCount-resources.get(r));
      }
    }
  }

  public void giveResource(Resource resource, int count){
    resources.put(resource, resources.get(resource) + count);
  }

  public void takeResource(Resource resource, int count){
    if(resources.get(resource) >= count){
      resources.put(resource, resources.get(resource) - count);
    }
  }

  public boolean hasEnough(Resource resource, int count){
    return resources.get(resource) >= count;
  }

  public Map<DevCard, Integer> getDevCards(){
    Map<DevCard, Integer> counts = emptyDevCardCounts();
    for (Map.Entry<DevCard, List<OwnedDevCard>> entry : this.devCardInventory.entrySet()) {
      counts.put(entry.getKey(), entry.getValue().size());
    }
    return counts;
  }

  public int getUnusedBoughtDevCardCount() {
    int count = 0;
    for (List<OwnedDevCard> cards : this.devCardInventory.values()) {
      for (OwnedDevCard card : cards) {
        if (card.getBoughtTurnId() >= 0 && (!card.isUsed() || card.getType() == DevCard.VICTORY_POINT)) {
          count++;
        }
      }
    }
    return count;
  }

  public void giveDevCard(DevCard devCard, int count, int boughtTurnId){
    giveDevCard(devCard, count, boughtTurnId, false);
  }

  public void giveDevCard(DevCard devCard, int count, int boughtTurnId, boolean used){
    List<OwnedDevCard> ownedCards = this.devCardInventory.get(devCard);
    for (int i = 0; i < count; i++) {
      ownedCards.add(new OwnedDevCard(devCard, boughtTurnId, used));
    }
  }

  public void giveDevCard(DevCard devCard, int count){
    giveDevCard(devCard, count, 0);
  }

  public boolean hasPlayableDevCard(DevCard devCard, int currentTurnId) {
    return getPlayableDevCard(devCard, currentTurnId).isPresent();
  }

  public Optional<OwnedDevCard> getPlayableDevCard(DevCard devCard, int currentTurnId) {
    return this.devCardInventory.get(devCard).stream()
        .filter(card -> card.canBePlayedOnTurn(currentTurnId))
        .findFirst();
  }

  public boolean hasDevCardBoughtThisTurn(DevCard devCard, int currentTurnId) {
    return this.devCardInventory.get(devCard).stream()
        .anyMatch(card -> card.wasBoughtOnTurn(currentTurnId));
  }

  public boolean removeDevCard(OwnedDevCard devCard) {
    return this.devCardInventory.get(devCard.getType()).remove(devCard);
  }

  public boolean hasUsedDevCardOnTurn(int turnId) {
    return this.lastDevCardUseTurnId == turnId;
  }

  public void markDevCardUsedOnTurn(int turnId) {
    this.lastDevCardUseTurnId = turnId;
  }

  private Map<DevCard, Integer> emptyDevCardCounts() {
    Map<DevCard, Integer> counts = new EnumMap<>(DevCard.class);
    for (DevCard devCard : DevCard.values()) {
      counts.put(devCard, 0);
    }
    return counts;
  }

  private Map<DevCard, List<OwnedDevCard>> emptyDevCardInventory() {
    Map<DevCard, List<OwnedDevCard>> inventory = new EnumMap<>(DevCard.class);
    for (DevCard devCard : DevCard.values()) {
      inventory.put(devCard, new ArrayList<>());
    }
    return inventory;
  }

  public int getPoint(){
    return this.points.get();
  }

  public int incPoints(int value){
    this.points.set(this.getPoint()+value);
    return this.points.get();
  }

  public int getVictoryPoints(){
    return this.victoryPoints.get();
  }

  public int incVictoryPoints(){
    return this.victoryPoints.incrementAndGet();
  }

  public int getKnightsUsed(){
    return this.knightsUsed.get();
  }

  public int incKnightsUsed(){
    return this.knightsUsed.incrementAndGet();
  }
}
