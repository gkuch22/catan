package com.catanteam.catan;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.catanteam.catan.service.GameService;
import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;

@SpringBootTest
class GameServiceTest {

  @Test
  void testCopyPlayersToGameState() {
    // GameService gameService = new GameService();
    // PlayerLobbyState[] players = new PlayerLobbyState[] {
    //   new PlayerLobbyState("a", "Player 1"),
    //   new PlayerLobbyState("b", "Player 2"),
    //   new PlayerLobbyState("c", "Player 3"),
    //   new PlayerLobbyState("d", "Player 4")
    // };
    // gameService.copyPlayersToGameState(players);
    
    // assert(gameService.getPlayerOrder().size() == 4);
    // assert(gameService.getPlayerOrder().contains("a"));
    // assert(gameService.getPlayerOrder().contains("b"));
    // assert(gameService.getPlayerOrder().contains("c"));
    // assert(gameService.getPlayerOrder().contains("d"));
  }

}
