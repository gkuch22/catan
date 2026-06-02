package com.catanteam.catan.controller;

import com.catanteam.catan.model.board_models.message.BuildHouseRequest;
import com.catanteam.catan.model.board_models.message.BuildRoadRequest;
import com.catanteam.catan.model.board_models.message.ExchangeRequest;
import com.catanteam.catan.model.board_models.message.UpgradeHouseRequest;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.requests.GeneralMessage;
import com.catanteam.catan.service.BoardService;
import com.catanteam.catan.service.GameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
@Slf4j
public class BoardController {

  private final BoardService boardService;
  private final GameService gameService;

  @MessageMapping("/init-board")
  public void initBoard(GeneralMessage request){
    log.info("init board in BoardController");
    boardService.initBoard();
  }

  @MessageMapping("/build-house")
  public void buildHouse(BuildHouseRequest request){
    log.info("build house on vertex[{}][{}] by player: {}", request.getRow(), request.getCol(), request.getPlayerId());
    gameService.submitBuildHouse(request.getRow(), request.getCol(), request.getPlayerId());
  }

  @MessageMapping("/upgrade-house")
  public void upgradeHouse(UpgradeHouseRequest request){
    log.info("upgrade house on vertex[{}][{}] by player: {}", request.getRow(), request.getCol(), request.getPlayerId());
    gameService.submitUpgradeHouse(request.getRow(), request.getCol(), request.getPlayerId());
  }

  @MessageMapping("/build-road")
  public void buildRoad(BuildRoadRequest request){
    log.info("build road on edge[{}][{}] by player: {}", request.getRow(), request.getCol(), request.getPlayerId());
    gameService.submitBuildRoad(request.getRow(), request.getCol(), request.getPlayerId());
  }

  @MessageMapping("/exchange-bank")
  public void exchangeBank(ExchangeRequest request){
    log.info("exchange with bank request: offering: {} requesting: {} by player: {}", request.getOffering(), request.getRequesting(), request.getPlayerId());
    gameService.submitExchangeBank(request.getOffering(), request.getRequesting(), request.getPlayerId());
  }


  @MessageMapping("/exchange-port")
  public void exchangePort(ExchangeRequest request){
    log.info("exchange with port request: offering: {} requesting: {} by player: {}", request.getOffering(), request.getRequesting(), request.getPlayerId());
    gameService.submitExchangePort(request.getOffering(), request.getRequesting(), request.getPlayerId());
  }

}
