package com.catanteam.catan.model.LobbyModels.LobbyMessages.requests;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.requests.GeneralMessage;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class JoinMessage extends GeneralMessage {
    private String playerName;
}
