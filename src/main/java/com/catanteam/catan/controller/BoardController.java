package com.catanteam.catan.controller;

import com.catanteam.catan.model.board_models.message.*;
import com.catanteam.catan.model.LobbyModels.LobbyMessages.requests.GeneralMessage;
import com.catanteam.catan.model.game_models.AdvanceTurnResponseType;
import com.catanteam.catan.model.game_models.messages.responses.AdvanceTurnResponse;
import com.catanteam.catan.service.BoardService;
import com.catanteam.catan.service.GameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
@Slf4j
public class BoardController {

  private final BoardService boardService;
  private final GameService gameService;
  private final SimpMessagingTemplate simpMessagingTemplate;

  private void sendPrivateMessage(String sessionId, Object payload) {
    SimpMessageHeaderAccessor sendHa = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
    sendHa.setSessionId(sessionId);
    sendHa.setLeaveMutable(true);
    this.simpMessagingTemplate.convertAndSendToUser(sessionId, "/queue/game", payload, sendHa.getMessageHeaders());
  }

  private void sendTurnDelayIfNeeded(String sessionId, AdvanceTurnResponseType result, int requestTurnId, Object requestPhase) {
    if (result == AdvanceTurnResponseType.TURN_ID_MISMATCH
        || (result == AdvanceTurnResponseType.PHASE_MISMATCH
            && (requestTurnId != gameService.getTurnId() || requestPhase != gameService.getCurrentPhase()))) {
      this.sendPrivateMessage(sessionId, new AdvanceTurnResponse(
          result.getValue(),
          gameService.getCurrentPlayerId(),
          gameService.getTurnId(),
          gameService.getCurrentColor(),
          gameService.getCurrentPhase()
      ));
    }
  }

  @MessageMapping("/init-board")
  public void initBoard(GeneralMessage request){
    log.info("init board in BoardController");
    boardService.initBoard();
  }

  @MessageMapping("/build-house")
  public void buildHouse(BuildHouseRequest request, SimpMessageHeaderAccessor headerAccessor){
    log.info("build house on vertex[{}][{}] by player: {}", request.getRow(), request.getCol(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.submitBuildHouse(request.getRow(), request.getCol(), request.getPlayerId(), request.getTurnId(),request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/upgrade-house")
  public void upgradeHouse(UpgradeHouseRequest request, SimpMessageHeaderAccessor headerAccessor){
    log.info("upgrade house on vertex[{}][{}] by player: {}", request.getRow(), request.getCol(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.submitUpgradeHouse(request.getRow(), request.getCol(), request.getPlayerId(),request.getTurnId(),request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/build-road")
  public void buildRoad(BuildRoadRequest request, SimpMessageHeaderAccessor headerAccessor){
    log.info("build road on edge[{}][{}] by player: {}", request.getRow(), request.getCol(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.submitBuildRoad(request.getRow(), request.getCol(), request.getPlayerId(),request.getTurnId(),request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/exchange-bank")
  public void exchangeBank(ExchangeRequest request, SimpMessageHeaderAccessor headerAccessor){
    log.info("exchange with bank request: offering: {} requesting: {} by player: {}", request.getOffering(), request.getRequesting(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.submitExchangeBank(request.getOffering(), request.getRequesting(), request.getPlayerId(), request.getTurnId(), request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/exchange-port")
  public void exchangePort(ExchangeRequest request, SimpMessageHeaderAccessor headerAccessor){
    log.info("exchange with port request: offering: {} requesting: {} by player: {}", request.getOffering(), request.getRequesting(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.submitExchangePort(request.getOffering(), request.getRequesting(), request.getPlayerId(), request.getTurnId(), request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/exchange-player")
  public void exchangePlayer(ExchangeRequest request, SimpMessageHeaderAccessor headerAccessor){
    log.info("exchange with player request: offering: {} requesting: {} by player: {}", request.getOffering(), request.getRequesting(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.submitExchangePlayer(request.getOffering(), request.getRequesting(), request.getPlayerId(), request.getTurnId(), request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/exchange-player-accept")
  public void exchangePlayerAccept(ExchangePlayerAcceptRequest request, SimpMessageHeaderAccessor headerAccessor) {
    log.info("exchange player accept request: offerId {}: from player: {}", request.getOfferId(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.exchangePlayerAccept(request.getOfferId(), request.getPlayerId(), request.getTurnId(), request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/exchange-player-decline")
  public void exchangePlayerDecline(ExchangePlayerAcceptRequest request, SimpMessageHeaderAccessor headerAccessor) {
    log.info("exchange player decline request: offerId {}: from player: {}", request.getOfferId(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.exchangePlayerDecline(request.getOfferId(), request.getPlayerId(), request.getTurnId(), request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/exchange-player-confirm")
  public void exchangePlayerConfirm(ExchangePlayerConfirmRequest request, SimpMessageHeaderAccessor headerAccessor) {
    log.info("exchange player confirm: offerId {}: playerId {} - {} acceptedId", request.getOfferId(), request.getPlayerId(), request.getAcceptingPlayerId());
    AdvanceTurnResponseType result = gameService.exchangePlayerConfirm(request.getOfferId(), request.getPlayerId(), request.getAcceptingPlayerId(), request.getTurnId(), request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

  @MessageMapping("/exchange-player-cancel")
  public void exchangePlayerCancel(ExchangePlayerCancelRequest request, SimpMessageHeaderAccessor headerAccessor) {
    log.info("exchange player cancel: offerId {}: playerId {}", request.getOfferId(), request.getPlayerId());
    AdvanceTurnResponseType result = gameService.exchangePlayerCancel(request.getOfferId(), request.getPlayerId(), request.getTurnId(), request.getTurnPhase());
    sendTurnDelayIfNeeded(headerAccessor.getSessionId(), result, request.getTurnId(), request.getTurnPhase());
  }

}
