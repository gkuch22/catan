package com.catanteam.catan.controller;

import com.catanteam.catan.model.board_models.Board;
import com.catanteam.catan.model.board_models.message.BuildHouseRequest;
import com.catanteam.catan.model.board_models.message.BuildRoadRequest;
import com.catanteam.catan.model.board_models.message.UpgradeHouseRequest;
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

  @MessageMapping("/init-board")
  @SendTo("/topic/board")
  public Board initBoard(){
    log.info("init board in BoardController");
    return boardService.initBoard();
  }

  @MessageMapping("/build-house")
  @SendTo("/topic/board")
  public Board buildHouse(BuildHouseRequest request){
    log.info("build house on vertex[{}][{}]", request.getRow(), request.getCol());
    return boardService.buildHouse(request.getRow(), request.getCol());
  }

  @MessageMapping("/upgrade-house")
  @SendTo("/topic/board")
  public Board upgradeHouse(UpgradeHouseRequest request){
    log.info("upgrade house on vertex[{}][{}]", request.getRow(), request.getCol());
    return boardService.upgradeHouse(request.getRow(), request.getCol());
  }

  @MessageMapping("/build-road")
  @SendTo("/topic/board")
  public Board buildRoad(BuildRoadRequest request){
    log.info("build road on edge[{}][{}]", request.getRow(), request.getCol());
    return boardService.buildRoad(request.getRow(), request.getCol());
  }

}
