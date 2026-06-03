package com.catanteam.catan.model.game_models.devcards;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Slf4j
public class DevBank {
  private static final Map<DevCard,Integer> totalCounts = new ConcurrentHashMap<>(Map.of(
    DevCard.KNIGHT,         14,
    DevCard.VICTORY_POINT,  5,
    DevCard.ROAD_BUILDING,  2,
    DevCard.YEAR_OF_PLENTY, 2,
    DevCard.MONOPOLY,       2
  ));

  private Deque<DevCard> devQueue;


  public DevBank(){
    this.devQueue = new ConcurrentLinkedDeque<>();
    List<DevCard> cards = new ArrayList<>();

    for (Map.Entry<DevCard, Integer> entry : totalCounts.entrySet()) {
      for (int i = 0; i < entry.getValue(); i++) {
        cards.add(entry.getKey());
      }
    }

    Collections.shuffle(cards);
    this.devQueue.addAll(cards);
  }

  public DevCard get(){
    DevCard card = this.devQueue.pollLast();
    if (card == null) {
      log.error("tried taking dev card from empty bank");
    }
    return card;
  }

  public boolean hasCards(){
    return !this.devQueue.isEmpty();
  }

  public int size(){
    return this.devQueue.size();
  }

  @Override
  public String toString() {
    return this.devQueue.toString();
  }
}
