package com.catanteam.catan;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.catanteam.catan.service.GameService;
import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;

import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimer;

class StartTimerTest {
  @Test
  void test() {
    StartTimer startTimer = new StartTimer(5, (payload) -> {
      System.out.println("Timer started: " + payload);
    }, (payload) -> {
      System.out.println("Timer ended: " + payload);
    });
    startTimer.startEvent();
  }
}
