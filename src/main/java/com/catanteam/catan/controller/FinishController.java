package com.catanteam.catan.controller;

import java.util.List;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import com.catanteam.catan.model.game_models.GameStage;
import com.catanteam.catan.model.game_models.PlayerFinishStats;
import com.catanteam.catan.model.game_models.messages.responses.FinishStatusResponse;
import com.catanteam.catan.service.GameService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Controller
@Slf4j
@RequiredArgsConstructor
public class FinishController {

    private final GameService gameService;

    @GetMapping("/finish")
    public String finish(){
        GameStage stage = gameService.getGameStage();
        if (stage == GameStage.LOBBY) {
            return "redirect:/lobby";
        }
        if (stage == GameStage.GAME) {
            return "redirect:/game";
        }

        return "forward:/index.html";
    }
    
    @MessageMapping("/playerStats")
    @SendTo("/queue/stats")
    public List<PlayerFinishStats> getPlayerStats(){
        return gameService.getPlayerFinishStats();
    }

    @MessageMapping("/finishStatus")
    @SendTo("/queue/finish-status")
    public FinishStatusResponse getFinishStatus() {
        long serverTime = System.currentTimeMillis();
        long finishedAtMs = gameService.getFinishedAtMs();
        long shutdownAtMs = finishedAtMs > 0L
            ? finishedAtMs + gameService.getFinishShutdownDelayMs()
            : serverTime + gameService.getFinishShutdownDelayMs();

        return new FinishStatusResponse("ok", serverTime, finishedAtMs, shutdownAtMs);
    }

    @MessageMapping("/game.exit")
    public void exitGame() {
        log.info("exit requested from finish page");
        gameService.shutdownGameProcess("finish page exit button");
    }
}
