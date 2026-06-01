package com.catanteam.catan.controller;

import com.catanteam.catan.model.board_models.message.BuildHouseRequest;
import com.catanteam.catan.model.board_models.message.BuildRoadRequest;
import com.catanteam.catan.model.board_models.message.UpgradeHouseRequest;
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

}
