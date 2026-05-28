package com.catanteam.catan.model.game_models.devcards;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.catanteam.catan.model.game_models.devcards.handlers.MonopolyHandler;
import com.catanteam.catan.model.game_models.devcards.handlers.RoadBuildingHandler;
import com.catanteam.catan.model.game_models.devcards.handlers.VictoryPointHandler;
import com.catanteam.catan.model.game_models.devcards.handlers.YearOfPlentyHandler;
import com.catanteam.catan.model.game_models.devcards.handlers.KnightHandler;

@Component
public class DevCardOrginizer {
    public Map<DevCard,DevHandler> handlerMapping;

    public DevCardOrginizer(){
        handlerMapping = new ConcurrentHashMap<>(
                            Map.of(
                                DevCard.KNIGHT, new KnightHandler(),
                                DevCard.VICTORY_POINT, new VictoryPointHandler(),
                                DevCard.MONOPOLY, new MonopolyHandler(),
                                DevCard.ROAD_BUILDING, new RoadBuildingHandler(),
                                DevCard.YEAR_OF_PLENTY, new YearOfPlentyHandler()
                            ));
    }

    public DevHandler getHandler(DevCard key){
        return this.handlerMapping.get(key);
    }
}
