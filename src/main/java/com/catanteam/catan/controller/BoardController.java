package com.catanteam.catan.controller;

import com.catanteam.catan.model.board_models.message.*;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.requests.GeneralMessage;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.service.BoardService;
import com.catanteam.catan.service.GameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.util.Map;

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

  @MessageMapping("/exchange-player")
  public void exchangePlayer(ExchangeRequest request){
    log.info("exchange with player request: offering: {} requesting: {} by player: {}", request.getOffering(), request.getRequesting(), request.getPlayerId());
    gameService.submitExchangePlayer(request.getOffering(), request.getRequesting(), request.getPlayerId());
  }

  @MessageMapping("/exchange-player-accept")
  public void exchangePlayerAccept(ExchangePlayerAcceptRequest request) {
    log.info("exchange player accept request: offerId {}: from player: {}", request.getOfferId(), request.getPlayerId());
    gameService.exchangePlayerAccept(request.getOfferId(), request.getPlayerId());
  }

  @MessageMapping("/exchange-player-confirm")
  public void exchangePlayerConfirm(ExchangePlayerConfirmRequest request) {
    log.info("exchange player confirm: offerId {}: playerId {} - {} acceptedId", request.getOfferId(), request.getPlayerId(), request.getAcceptingPlayerId());
    gameService.exchangePlayerConfirm(request.getOfferId(), request.getPlayerId(), request.getAcceptingPlayerId());
  }

  @MessageMapping("/exchange-player-cancel")
  public void exchangePlayerCancel(ExchangePlayerCancelRequest request) {
    log.info("exchange player cancel: offerId {}: playerId {}", request.getOfferId(), request.getPlayerId());
    gameService.exchangePlayerCancel(request.getOfferId(), request.getPlayerId());
  }

  @MessageMapping("/get-players")
  public void getPlayers() {
    log.info("get players request");
    gameService.getPlayersMap();
  }

}
