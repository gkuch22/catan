package com.catanteam.catan.controller;

import com.catanteam.catan.model.board_models.Board;
import com.catanteam.catan.service.BoardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
@Slf4j
public class BoardController {

  private final BoardService boardService;

  private Board board;

  @MessageMapping("/init-board")
  @SendTo("/topic/board")
  public Board initBoard(){
    log.info("init board in BoardController");
    if(this.board == null){
      this.board = boardService.initBoard();
    }
    return this.board;
  }

}
