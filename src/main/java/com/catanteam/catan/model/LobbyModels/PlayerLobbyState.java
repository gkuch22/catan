package com.catanteam.catan.model.LobbyModels;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
public class PlayerLobbyState {
    private String id;
    private String name;
    private boolean ready;

    public PlayerLobbyState(String id, String name) {
        this.id = id;
        this.name = name;
        this.ready = false;
    }
}
