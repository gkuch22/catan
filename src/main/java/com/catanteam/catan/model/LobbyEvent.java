package com.catanteam.catan.model;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class LobbyEvent {
    // Event types: PLAYER_LIST, GAME_STARTED
    private String type;
    private List<Player> players;
}
