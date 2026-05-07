package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;
import lombok.AllArgsConstructor;
import lombok.Data;


@Data
@AllArgsConstructor
public abstract class AbstractResponse {
    protected String status; // "success" or "error"
    protected String type; // "join", "ready", "leave", "start", etc.
}
