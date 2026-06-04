package com.catanteam.catan.model.game_models.achievements;

import com.catanteam.catan.model.game_models.GameContext;
import com.catanteam.catan.model.game_models.Player;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LargestArmyAchievement extends Achievement{
    private static final int MIN_KNIGHTS_COUNT = 3;

    private int largestArmy;

    public LargestArmyAchievement(){
        super(null);
        largestArmy = 0;
    }

    @Override
    public void acheive(AchievementData data){
        GameContext ctx = data.getCtx();
        String currentPlayerId = data.getPlayerId();

        Player currentPlayer = ctx.getGameState().getPlayers().get(currentPlayerId);
        if(currentPlayer == null){
            return;
        }
        
        int playerArmy = currentPlayer.getKnightsUsed();
        
        if(playerArmy>=MIN_KNIGHTS_COUNT && playerArmy>largestArmy){
            if(currentPlayerId.equals(this.playerId)){
                this.largestArmy = playerArmy;
                return;
            }

            Player playerWithLargestArmy = getCurrentLargestArmyPlayer(ctx);
            if(playerWithLargestArmy!=null){
                playerWithLargestArmy.incPoints(-2);
                playerWithLargestArmy.setHasLargestArmy(false);
            }

            this.playerId = currentPlayerId;
            this.largestArmy = playerArmy;
            currentPlayer.incPoints(2);
            currentPlayer.setHasLargestArmy(true);
            log.info("Player with Largest Army {}: {}",this.largestArmy,currentPlayer.getName());
        }

        // send messages to players
    }

    private Player getCurrentLargestArmyPlayer(GameContext ctx){
        if(this.playerId == null){
            return null;
        }
        return ctx.getGameState().getPlayers().get(this.playerId);
    }
}
