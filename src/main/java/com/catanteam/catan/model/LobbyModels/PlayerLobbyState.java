package com.catanteam.catan.model.LobbyModels;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PlayerLobbyState {
    private String id;
    private String name;
    private boolean ready;
}
