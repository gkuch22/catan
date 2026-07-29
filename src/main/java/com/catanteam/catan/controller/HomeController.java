package com.catanteam.catan.controller;
import com.catanteam.catan.model.game_models.GameStage;
import com.catanteam.catan.service.GameService;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;


@Controller
public class HomeController {
    private final GameService gameService;

    public HomeController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping(value = {
        "/",
    })
    public String home() {
        GameStage stage = gameService.getGameStage();
        if (stage == GameStage.GAME) {
            return "redirect:/game";
        }
        if (stage == GameStage.FINISH) {
            return "redirect:/finish";
        }

        return "redirect:/lobby";
    }

    @GetMapping(value = {
        "/game",
        "/board",
        "/game/control",
        "/game/devcards",
    })
    public String gamePage() {
        GameStage stage = gameService.getGameStage();
        if (stage == GameStage.LOBBY) {
            return "redirect:/lobby";
        }
        if (stage == GameStage.FINISH) {
            return "redirect:/finish";
        }

        return "forward:/index.html";
    }
}
