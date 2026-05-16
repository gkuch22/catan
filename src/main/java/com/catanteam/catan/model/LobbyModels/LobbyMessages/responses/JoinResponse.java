package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;
import lombok.Data;
import lombok.EqualsAndHashCode;

import com.catanteam.catan.model.LobbyModels.LobbyEventType;

@Data
@EqualsAndHashCode(callSuper = true)
public class JoinResponse extends AbstractResponse {
    private String playerId;
    private String playerName; 
    private Boolean itsYou;

    public JoinResponse(String status,String playerId, String playerName,Boolean itsyou) {
        super(status, LobbyEventType.JOIN.getValue());
        this.playerId = playerId;
        this.playerName = playerName;
        this.itsYou = itsyou;
    }

    public JoinResponse(String status) {
        this(status, null, null,false);
    }


    public static JoinResponse getJoin(String status,String playerId, String playerName,Boolean itsyou){
        JoinResponse res = new JoinResponse(status,playerId,playerName,itsyou);
        res.setType(LobbyEventType.JOIN.getValue());
        return res;
    }

    public static JoinResponse getAck(String status,String playerId, String playerName,Boolean itsyou){
        JoinResponse res = new JoinResponse(status,playerId,playerName,itsyou);
        res.setType(LobbyEventType.ACK.getValue());
        return res;
    }
}

