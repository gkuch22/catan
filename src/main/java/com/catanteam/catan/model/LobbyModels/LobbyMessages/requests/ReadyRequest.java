package com.catanteam.catan.model.LobbyModels.LobbyMessages.requests;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ReadyRequest {
    private String playerId;
}
