package com.catanteam.catan.model.LobbyModels.LobbyMessages.requests;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class LeaveRequest {
    private String playerId;
}
