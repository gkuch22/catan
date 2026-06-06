package com.catanteam.catan.controller;

import java.util.List;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import com.catanteam.catan.model.game_models.PlayerFinishStats;
import com.catanteam.catan.service.GameService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Controller
@Slf4j
@RequiredArgsConstructor
public class FinishController {

    private final GameService gameService;

    
    @MessageMapping("/playerStats")
    @SendTo("/queue/stats")
    public List<PlayerFinishStats> getPlayerStats(){
        return gameService.getPlayerFinishStats();
    }
}
