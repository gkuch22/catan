package com.catanteam.catan;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.catanteam.catan.model.LobbyModels.PlayerLobbyState;
import com.catanteam.catan.service.LobbyService;

class LobbyServiceTest {

  @Test
  void ackRemovesPendingPlayerAndRejectsDuplicateAck() {
    LobbyService lobbyService = new LobbyService();
    PlayerLobbyState player = lobbyService.addPlayer("Achi");

    lobbyService.ackPlayer(player.getId(), player.getName());

    assertThrows(
        IllegalArgumentException.class,
        () -> lobbyService.ackPlayer(player.getId(), player.getName())
    );
  }

  @Test
  void addPlayerRejectsActivePlayerName() {
    LobbyService lobbyService = new LobbyService();
    PlayerLobbyState player = lobbyService.addPlayer("Achi");
    lobbyService.ackPlayer(player.getId(), player.getName());

    assertThrows(IllegalArgumentException.class, () -> lobbyService.addPlayer("achi"));
  }

  @Test
  void toggleReadyChangesPlayerReadinessUnderServiceLock() {
    LobbyService lobbyService = new LobbyService();
    PlayerLobbyState player = lobbyService.addPlayer("Achi");
    lobbyService.ackPlayer(player.getId(), player.getName());

    assertTrue(lobbyService.toggleReady(player.getId()));
    assertTrue(lobbyService.getPlayerById(player.getId()).isReady());

    assertTrue(lobbyService.toggleReady(player.getId()));
    assertFalse(lobbyService.getPlayerById(player.getId()).isReady());

    assertFalse(lobbyService.toggleReady("missing-player"));
  }
}
