package com.catanteam.catan.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;


@Controller
public class HomeController {
    @GetMapping(value = {
        "/",
        "/Lobby",
        "/game",
        "/board",
        "/game/control",
        "/game/devcards",
        "/finish"
    })
    public String home() {
        return "forward:/index.html";
    }
}
