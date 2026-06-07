package com.catanteam.catan.service;

import com.catanteam.catan.model.board_models.*;
import com.catanteam.catan.model.board_models.message.ExchangeCancelResponse;
import com.catanteam.catan.model.board_models.message.PlayerExchangeAcceptedResponse;
import com.catanteam.catan.model.board_models.message.PlayerExchangeOffer;
import com.catanteam.catan.model.game_models.GameState;
import com.catanteam.catan.model.game_models.Player;
import com.catanteam.catan.model.game_models.TurnModels.TurnPhase;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.GameStep;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.HouseAction;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.EventActions.RoadAction;
import com.catanteam.catan.model.game_models.messages.responses.BankStateResponse;
import com.catanteam.catan.model.game_models.messages.responses.BuildingBankResponse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@Slf4j
public class BoardService {
  private static final List<Resource> RESOURCE_CARDS = List.of(
      Resource.WOOD,
      Resource.STONE,
      Resource.WHEAT,
      Resource.BRICK,
      Resource.SHEEP
  );

  private final SimpMessagingTemplate messagingTemplate;
  private final GameState gameState;
  private final GameLogService gameLogService;

  @Autowired
  public BoardService(SimpMessagingTemplate messagingTemplate, GameState gameState, GameLogService gameLogService) {
    this.messagingTemplate = messagingTemplate;
    this.gameState = gameState;
    this.gameLogService = gameLogService;
  }

  public BoardService(SimpMessagingTemplate messagingTemplate, GameState gameState) {
    this(messagingTemplate, gameState, new GameLogService(messagingTemplate, gameState));
  }

  private Board board;
  public ResourceBank resourceBank;

  private final Map<String, PlayerExchangeOffer> activeOffers = new HashMap<>();

  public Board getBoard() {
    return this.board;
  }

  private void publishBoard(){
    messagingTemplate.convertAndSend("/topic/board", this.board);
  }

  public void publishResources(Player player){
    messagingTemplate.convertAndSend("/topic/player/" + player.getId() + "/resources", player.getResources());
  }

  public void publishBuildingBank(Player player) {
    if(player == null){
      return;
    }
    messagingTemplate.convertAndSend("/game/buildingbank/" + player.getId(), new BuildingBankResponse(player));
  }

  public Map<Resource, Integer> getResourceBankSnapshot() {
    if(resourceBank == null){
      return Map.of();
    }
    return resourceBank.getResources();
  }

  public void publishBankResources() {
    messagingTemplate.convertAndSend("/game/bank", new BankStateResponse(getResourceBankSnapshot(), null));
  }

  public Robber getRobber() {
    if(this.board == null){
      return null;
    }

    for(Hex[] hexRow : this.board.getHexMatrix()){
      for(Hex hex : hexRow){
        if(hex.getRobber() != null){
          return hex.getRobber();
        }
      }
    }
    return null;
  }

  public Hex getHexAt(int row, int col) {
    if(!hexInBounds(row, col)){
      return null;
    }
    return this.board.getHexAt(row, col);
  }

  public boolean canMoveRobberTo(int row, int col) {
    if(!hexInBounds(row, col)){
      return false;
    }

    return this.board.getHexAt(row, col).getRobber() == null;
  }

  public boolean moveRobber(int row, int col) {
    if(!canMoveRobberTo(row, col)){
      return false;
    }

    Robber currentRobber = getRobber();
    if(currentRobber != null && hexInBounds(currentRobber.getRow(), currentRobber.getCol())){
      this.board.getHexAt(currentRobber.getRow(), currentRobber.getCol()).setRobber(null);
    }

    this.board.getHexAt(row, col).setRobber(new Robber(row, col));
    publishBoard();
    return true;
  }

  public void moveRobberToDesertOrFirstAvailable() {
    if(this.board == null){
      return;
    }

    Hex desert = getDesertHex();
    if(desert != null && moveRobber(desert.getRow(), desert.getCol())){
      return;
    }

    Hex[][] hexes = this.board.getHexMatrix();
    for(Hex[] hexRow : hexes){
      for(Hex hex : hexRow){
        if(moveRobber(hex.getRow(), hex.getCol())){
          return;
        }
      }
    }
  }

  public List<String> getOtherHouseOwnerIdsAroundHex(int row, int col, String currentPlayerId) {
    Hex hex = getHexAt(row, col);
    if(hex == null){
      return List.of();
    }

    Set<String> ownerIds = new HashSet<>();
    for(Vertex vertex : getHexVertices(hex)){
      House house = vertex.getHouse();
      if(house == null || house.getOwner() == null){
        continue;
      }

      String ownerId = house.getOwner().getId();
      if(ownerId != null && !ownerId.equals(currentPlayerId)){
        ownerIds.add(ownerId);
      }
    }

    return new ArrayList<>(ownerIds);
  }

  public boolean stealRandomResourceFromPlayer(String fromPlayerId, String toPlayerId) {
    Player fromPlayer = this.gameState.getPlayers().get(fromPlayerId);
    Player toPlayer = this.gameState.getPlayers().get(toPlayerId);
    if(fromPlayer == null || toPlayer == null || fromPlayer.getId().equals(toPlayer.getId())){
      return false;
    }

    List<Resource> availableResources = new ArrayList<>();
    for(Resource resource : List.of(Resource.WOOD, Resource.STONE, Resource.WHEAT, Resource.BRICK, Resource.SHEEP)){
      int count = fromPlayer.getResources().getOrDefault(resource, 0);
      for(int i = 0; i < count; i++){
        availableResources.add(resource);
      }
    }

    if(availableResources.isEmpty()){
      return false;
    }

    Resource resource = availableResources.get(new Random().nextInt(availableResources.size()));
    fromPlayer.giveResource(resource, -1);
    toPlayer.giveResource(resource, 1);
    publishResources(fromPlayer);
    publishResources(toPlayer);
    return true;
  }

  public List<String> getPlayerIdsWithAtLeastResourceCards(int minCards) {
    if(gameState.getPlayers() == null){
      return List.of();
    }

    List<String> playerIds = new ArrayList<>();
    for(Player player : gameState.getPlayers().values()){
      if(getResourceCardCount(player) >= minCards){
        playerIds.add(player.getId());
      }
    }
    return playerIds;
  }

  public boolean canDropHalfFromPlayer(String playerId, List<Resource> resources) {
    Player player = gameState.getPlayers().get(playerId);
    if(player == null || resources == null){
      return false;
    }

    int totalCards = getResourceCardCount(player);
    if(totalCards < 8 || resources.size() != totalCards / 2){
      return false;
    }

    Map<Resource, Integer> selectedResources = new HashMap<>();
    for(Resource resource : resources){
      if(resource == null || resource == Resource.DESERT){
        return false;
      }
      selectedResources.put(resource, selectedResources.getOrDefault(resource, 0) + 1);
    }

    for(Map.Entry<Resource, Integer> entry : selectedResources.entrySet()){
      if(player.getResources().getOrDefault(entry.getKey(), 0) < entry.getValue()){
        return false;
      }
    }

    return true;
  }

  public void dropHalfOfLargeHands(Map<String, List<Resource>> selectedResourcesByPlayer) {
    if(gameState.getPlayers() == null){
      return;
    }

    for(Player player : gameState.getPlayers().values()){
      if(selectedResourcesByPlayer != null && selectedResourcesByPlayer.containsKey(player.getId())){
        continue;
      }

      int totalCards = getResourceCardCount(player);
      if(totalCards < 8){
        continue;
      }

      int dropCount = totalCards / 2;
      List<Resource> selectedResources = selectedResourcesByPlayer == null ? null : selectedResourcesByPlayer.get(player.getId());
      if(canDropHalfFromPlayer(player.getId(), selectedResources)){
        dropResourcesFromPlayer(player, selectedResources);
      }else{
        dropRandomResourcesFromPlayer(player, dropCount);
      }
    }
  }

  public boolean dropSelectedResourcesFromPlayer(String playerId, List<Resource> resources) {
    if(!canDropHalfFromPlayer(playerId, resources)){
      return false;
    }

    Player player = gameState.getPlayers().get(playerId);
    dropResourcesFromPlayer(player, resources);
    return true;
  }

  private int getResourceCardCount(Player player) {
    if(player == null || player.getResources() == null){
      return 0;
    }

    int total = 0;
    for(Resource resource : RESOURCE_CARDS){
      total += player.getResources().getOrDefault(resource, 0);
    }
    return total;
  }

  private void dropRandomResourcesFromPlayer(Player player, int count) {
    List<Resource> availableResources = new ArrayList<>();
    for(Resource resource : RESOURCE_CARDS){
      int resourceCount = player.getResources().getOrDefault(resource, 0);
      for(int i = 0; i < resourceCount; i++){
        availableResources.add(resource);
      }
    }

    Collections.shuffle(availableResources);
    dropResourcesFromPlayer(player, availableResources.subList(0, Math.min(count, availableResources.size())));
  }

  private void dropResourcesFromPlayer(Player player, List<Resource> resources) {
    if(player == null || resources == null || resources.isEmpty()){
      return;
    }

    for(Resource resource : resources){
      player.giveResource(resource, -1);
      if(resourceBank != null){
        resourceBank.giveResource(resource, 1);
      }
    }
    publishResources(player);
    publishBankResources();
    gameLogService.record(
        "DROP_CARDS",
        player.getName() + " dropped " + resources.size() + " resources",
        player.getId()
    );
  }

  private Player getCurrentTurnPlayer(String playerId) {
    if(playerId == null || !gameState.getPlayers().containsKey(playerId)){
      log.error("player with id {} does not exist", playerId);
      return null;
    }

    List<String> playerOrder = gameState.getPlayerOrder();
    int currentPlayerIndex = gameState.getCurrentPlayerIndex();
    if(playerOrder == null || playerOrder.isEmpty()
        || currentPlayerIndex < 0 || currentPlayerIndex >= playerOrder.size()){
      log.error("no active turn while player {} tried to move", playerId);
      return null;
    }

    String currentPlayerId = playerOrder.get(currentPlayerIndex);
    if(!playerId.equals(currentPlayerId)){
      log.error("its not turn for player {}", playerId);
      return null;
    }

    return gameState.getPlayers().get(playerId);
  }

  public void distributeResources(int diceNumber){
    log.info("distributeResources: dice received {}",  diceNumber);
    Map<String, Player> players = gameState.getPlayers();
    Map<String, Map<Resource, Integer>> gainedResourcesByPlayer = new HashMap<>();

    Map<Resource, Map<String, Integer>> resourceMap = getPendingResources(diceNumber);
    for(Resource resource : resourceMap.keySet()){
      Map<String, Integer> playerCounts = resourceMap.get(resource);
      int needed = 0;
      for(int count : playerCounts.values()) needed += count;
      int available = resourceBank.get(resource);

      if(needed <= available){
        for(String playerId : playerCounts.keySet()){
          int count = playerCounts.get(playerId);
          resourceBank.takeResource(resource, count);
          players.get(playerId).giveResource(resource, count);
          addGainedResource(gainedResourcesByPlayer, playerId, resource, count);
        }

      }else if(playerCounts.size() == 1){
        Map.Entry<String, Integer> entry = playerCounts.entrySet().iterator().next();
        int count = Math.min(entry.getValue(), available);
        resourceBank.takeResource(resource, count);
        players.get(entry.getKey()).giveResource(resource, count);
        addGainedResource(gainedResourcesByPlayer, entry.getKey(), resource, count);
      }
    }

    for(Player player : players.values()){
      publishResources(player);
    }
    publishBankResources();
    logResourceGains(gainedResourcesByPlayer);
  }

  private Map<Resource, Map<String, Integer>> getPendingResources(int diceNumber){
    Hex[][] hexes = this.board.getHexMatrix();
    Map<Resource, Map<String, Integer>> resourceMap = new HashMap<>();

    for(Hex[] hexRow : hexes){
      for(Hex hex : hexRow){
        if(Resource.DESERT == hex.getResource()) continue;
        if(diceNumber != hex.getDiceNumber()) continue;
        if(hex.getRobber() != null) continue;

        Resource resource = hex.getResource();

        List<Vertex> hexVertices = getHexVertices(hex);
        for(Vertex vertex : hexVertices){
          if(vertex.getHouse() == null) continue;
          House house = vertex.getHouse();
          int count = House.HouseType.SMALL == house.getHouseType() ? 1 : 2;

          Map<String, Integer> playerCounts = resourceMap.computeIfAbsent(resource, k -> new HashMap<>());
          String ownerId = house.getOwner().getId();
          int curr = playerCounts.computeIfAbsent(ownerId, k -> 0);

          playerCounts.put(ownerId, curr + count);
        }
      }
    }
    return resourceMap;
  }

  private List<Vertex> getHexVertices(Hex hex) {
    List<Vertex> result = new ArrayList<>();
    Vertex[][] vertices = this.board.getVertexMatrix();
    int hexRow = hex.getRow();
    int hexCol = hex.getCol();

    int mid = BoardConstants.HEX_ROW_COUNTS.length / 2;
    if(hexRow < mid){
      int vRow = 2*hexRow;
      int vCol = hexCol;

      result.add(vertices[vRow][vCol]);
      result.add(vertices[vRow + 1][vCol]);
      result.add(vertices[vRow + 1][vCol + 1]);
      result.add(vertices[vRow + 2][vCol]);
      result.add(vertices[vRow + 2][vCol + 1]);
      result.add(vertices[vRow + 3][vCol + 1]);

    }else if (hexRow == mid){
      int vRow = 2*hexRow;
      int vCol = hexCol;

      result.add(vertices[vRow][vCol]);
      result.add(vertices[vRow + 1][vCol]);
      result.add(vertices[vRow + 1][vCol + 1]);
      result.add(vertices[vRow + 2][vCol]);
      result.add(vertices[vRow + 2][vCol + 1]);
      result.add(vertices[vRow + 3][vCol]);

    }else{
      int vRow = 2*hexRow;
      int vCol = hexCol + 1;

      result.add(vertices[vRow][vCol]);
      result.add(vertices[vRow + 1][vCol - 1]);
      result.add(vertices[vRow + 1][vCol]);
      result.add(vertices[vRow + 2][vCol - 1]);
      result.add(vertices[vRow + 2][vCol]);
      result.add(vertices[vRow + 3][vCol - 1]);
    }

    return result;
  }

  public void distributeResourcesAroundHouse(int row, int col, String playerId) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return;
    }
    if(resourceBank == null){
      log.error("resource bank is not initialized");
      return;
    }
    if(!vertexInBounds(row, col)){
      log.error("vertex[{}][{}] is out of bounds while distributing house resources", row, col);
      return;
    }

    Map<Resource, Integer> pendingResources = new HashMap<>();
    Map<String, Map<Resource, Integer>> gainedResourcesByPlayer = new HashMap<>();
    Hex[][] hexes = this.board.getHexMatrix();

    for(Hex[] hexRow : hexes){
      for(Hex hex : hexRow){
        Resource resource = hex.getResource();
        if(Resource.DESERT == resource) continue;

        for(Vertex vertex : getHexVertices(hex)){
          if(vertex.getRow() == row && vertex.getCol() == col){
            pendingResources.put(resource, pendingResources.getOrDefault(resource, 0) + 1);
            break;
          }
        }
      }
    }

    for(Map.Entry<Resource, Integer> entry : pendingResources.entrySet()){
      Resource resource = entry.getKey();
      int count = Math.min(entry.getValue(), resourceBank.get(resource));
      if(count <= 0) continue;

      resourceBank.takeResource(resource, count);
      player.giveResource(resource, count);
      addGainedResource(gainedResourcesByPlayer, player.getId(), resource, count);
    }

    publishResources(player);
    publishBankResources();
    logResourceGains(gainedResourcesByPlayer);
  }

  public boolean canTakeResourcesFromBank(List<Resource> resources) {
    if(resourceBank == null || resources == null || resources.size() != 2){
      return false;
    }

    Map<Resource, Integer> requestedResources = new HashMap<>();
    for(Resource resource : resources){
      if(resource == null || resource == Resource.DESERT){
        return false;
      }
      requestedResources.put(resource, requestedResources.getOrDefault(resource, 0) + 1);
    }

    for(Map.Entry<Resource, Integer> entry : requestedResources.entrySet()){
      if(!resourceBank.hasEnough(entry.getKey(), entry.getValue())){
        return false;
      }
    }

    return true;
  }

  public int takeResourcesFromBankForPlayer(String playerId, List<Resource> resources) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null || !canTakeResourcesFromBank(resources)){
      return 0;
    }

    int takenCount = 0;
    for(Resource resource : resources){
      resourceBank.takeResource(resource, 1);
      player.giveResource(resource, 1);
      takenCount++;
    }

    publishResources(player);
    publishBankResources();
    return takenCount;
  }

  public int takeRandomResourcesFromBankForPlayer(String playerId, int count) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null || resourceBank == null || count <= 0){
      return 0;
    }

    List<Resource> selectedResources = new ArrayList<>();
    Random random = new Random();
    for(int i = 0; i < count; i++){
      List<Resource> availableResources = new ArrayList<>();
      for(Resource resource : List.of(Resource.WOOD, Resource.STONE, Resource.WHEAT, Resource.BRICK, Resource.SHEEP)){
        if(resourceBank.get(resource) > 0){
          availableResources.add(resource);
        }
      }

      if(availableResources.isEmpty()){
        break;
      }

      Resource resource = availableResources.get(random.nextInt(availableResources.size()));
      resourceBank.takeResource(resource, 1);
      player.giveResource(resource, 1);
      selectedResources.add(resource);
    }

    if(!selectedResources.isEmpty()){
      publishResources(player);
      publishBankResources();
    }
    return selectedResources.size();
  }

  public void exchangeBank(Map<Resource, Integer> offering, Map<Resource, Integer> requesting, String playerId){
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return;
    }
    if (!validExchangeResources(offering, requesting)) {
      return;
    }

    int totalOffered = 0;
    for (Map.Entry<Resource, Integer> entry : offering.entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if(count % 4 != 0){
        log.error("invalid bank exchange ratio: resource {} - {} count", resource, count);
        return;
      }
      if(!player.hasEnough(resource, count)){
        log.error("player does not have enough resource {} - {} count", resource, count);
        return;
      }
      totalOffered += count;
    }

    int totalRequested = 0;
    for (Map.Entry<Resource, Integer> entry : requesting.entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if (!resourceBank.hasEnough(resource, count)) {
        log.error("bank does not have enough resource {} - {} count", resource,  count);
        return;
      }
      totalRequested += count;
    }

    if(totalOffered / 4 !=  totalRequested){
      log.error("incorrect exchange ratio of offered {} - {} requested", totalOffered, totalRequested);
      return;
    }

    if (exchangesSameResource(offering, requesting)) return;

    log.info("exchanging player resources with bank");
    for (Map.Entry<Resource, Integer> entry : offering.entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      player.takeResource(resource, count);
      resourceBank.addResource(resource, count);
    }
    for (Map.Entry<Resource, Integer> entry : requesting.entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      resourceBank.takeResource(resource, count);
      player.giveResource(resource, count);
    }

    publishResources(player);
    publishBankResources();
  }

  public void exchangePort(Map<Resource, Integer> offering, Map<Resource, Integer> requesting, String playerId){
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return;
    }
    if (!validExchangeResources(offering, requesting)) {
      return;
    }

    Set<Port.PortType> playerPortTypes = getPlayerPortTypes(player);
    if(playerPortTypes.isEmpty()){
      log.error("player does not have any port");
      return;
    }

    Resource offeringResource = null;
    int offeringCount = 0;
    for(Map.Entry<Resource, Integer> entry : offering.entrySet()){
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if(count > 0){
        if(offeringResource != null){
          log.error("port exchange only allow offering only one kind of resource");
          return;
        }
        offeringResource = resource;
        offeringCount = count;
      }
    }

    if(offeringResource == null){
      log.error("player did not offer anything to port exchange");
      return;
    }

    int ratio = getPortRationForResource(offeringResource, playerPortTypes);
    if(ratio == -1){
      log.error("player does not have special port for resource: {}", offeringResource);
      return;
    }
    if(offeringCount % ratio != 0){
      log.error("player did not offer correct amount for port ratio");
      return;
    }
    if(!player.hasEnough(offeringResource, offeringCount)){
      log.error("player does not have enough resource {} - {} count", offeringResource, offeringCount);
      return;
    }

    int totalRequested = 0;
    for (Map.Entry<Resource, Integer> entry : requesting.entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if (!resourceBank.hasEnough(resource, count)) {
        log.error("bank does not have enough resource {} - {} count", resource,  count);
        return;
      }
      totalRequested += count;
    }

    if(totalRequested == 0){
      log.error("player did not request for any resource");
      return;
    }

    if(offeringCount / ratio != totalRequested){
      log.error("player did not offer correct amount of port ratio: offered {} / {} ratio != {} requested", offeringCount, ratio, totalRequested);
      return;
    }

    if(requesting.getOrDefault(offeringResource, 0) > 0){
      log.error("offering and requesting same resource: {} not allowed", offeringResource);
      return;
    }

    log.info("exchanging player resources with port");
    player.takeResource(offeringResource, offeringCount);
    resourceBank.addResource(offeringResource, offeringCount);

    for (Map.Entry<Resource, Integer> entry : requesting.entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      resourceBank.takeResource(resource, count);
      player.giveResource(resource, count);
    }

    publishResources(player);
    publishBankResources();
  }


  public void exchangePlayer(Map<Resource, Integer> offering, Map<Resource, Integer> requesting, String playerId){
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return;
    }
    if (!validExchangeResources(offering, requesting)) {
      return;
    }

    for(Map.Entry<Resource, Integer> entry : offering.entrySet()){
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if (!player.hasEnough(resource, count)) {
        log.error("player does not have enough resource: {} to offer", resource);
        return;
      }
    }

    if (exchangesSameResource(offering, requesting)) return;

    String offerId = UUID.randomUUID().toString();
    PlayerExchangeOffer offer = new PlayerExchangeOffer(offerId, player.getId(), offering, requesting);
    activeOffers.put(offerId, offer);

    log.info("exchangePlayer sending offer request to players");
    for (Player other : gameState.getPlayers().values()) {
      if (playerId.equals(other.getId())) continue;
      messagingTemplate.convertAndSend("/topic/player/" + other.getId() + "/exchange-offer", offer);
    }
    messagingTemplate.convertAndSend("/topic/player/" + playerId + "/exchange-offer-sent", offer);
  }

  public void exchangePlayerAccept(String offerId, String playerId){
    PlayerExchangeOffer offer = activeOffers.get(offerId);
    if (offer == null) {
      log.error("offer {} not found", offerId);
      return;
    }

    if (!offer.getFromPlayerId().equals(gameState.getCurrentPlayerId())) {
      log.error("offer {} cannot be accepted outside player {}'s current turn", offerId, offer.getFromPlayerId());
      return;
    }
    if (offer.getFromPlayerId().equals(playerId)) {
      log.error("player {} cannot accept their own offer {}", playerId, offerId);
      return;
    }

    Player acceptingPlayer = gameState.getPlayers().get(playerId);
    if (acceptingPlayer == null) return;

    for (Map.Entry<Resource, Integer> entry : offer.getRequesting().entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if (!acceptingPlayer.hasEnough(resource, count)) {
        log.error("accepting player does not have enough resource: {} to exchange offer", resource);
        return;
      }
    }

    log.info("exchangePlayerAccept player {} accepted offer {}",  playerId, offerId);
    messagingTemplate.convertAndSend("/topic/player/" + offer.getFromPlayerId() + "/exchange-accepted",
            new PlayerExchangeAcceptedResponse(offerId, playerId)
    );
  }

  public void exchangePlayerDecline(String offerId, String playerId){
    PlayerExchangeOffer offer = activeOffers.get(offerId);
    if (offer == null) {
      log.error("offer {} not found", offerId);
      return;
    }

    if (!offer.getFromPlayerId().equals(gameState.getCurrentPlayerId())) {
      log.error("offer {} cannot be declined outside player {}'s current turn", offerId, offer.getFromPlayerId());
      return;
    }
    if (offer.getFromPlayerId().equals(playerId)) {
      log.error("player {} cannot decline their own offer {}", playerId, offerId);
      return;
    }

    Player acceptingPlayer = gameState.getPlayers().get(playerId);
    if (acceptingPlayer == null) return;

    log.info("exchangePlayerDecline player {} declined offer {}",  playerId, offerId);
    messagingTemplate.convertAndSend("/topic/player/" + offer.getFromPlayerId() + "/exchange-declined",
            new PlayerExchangeAcceptedResponse(offerId, playerId)
    );
  }

  public void exchangePlayerConfirm(String offerId, String playerId, String acceptingPlayerId){
    PlayerExchangeOffer offer = activeOffers.get(offerId);
    if (offer == null) {
      log.error("offer {} not found", offerId);
      return;
    }
    if (!offer.getFromPlayerId().equals(playerId)) {
      log.error("player: {} is not the owner of offer: {}", playerId, offerId);
      return;
    }

    Player playerA = gameState.getPlayers().get(playerId);
    Player playerB = gameState.getPlayers().get(acceptingPlayerId);
    if (playerA == null || playerB == null) return;

    for (Map.Entry<Resource, Integer> entry : offer.getOffering().entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if (!playerA.hasEnough(resource, count)) {
        log.error("player A no longer has enough resource: {} to complete exchange", resource);
        return;
      }
    }
    for (Map.Entry<Resource, Integer> entry : offer.getRequesting().entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if (!playerB.hasEnough(resource, count)) {
        log.error("player B no longer has enough resource: {} to complete exchange", resource);
        return;
      }
    }

    for (Map.Entry<Resource, Integer> entry : offer.getOffering().entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if (count <= 0) continue;
      playerA.takeResource(resource, count);
      playerB.giveResource(resource, count);
    }
    for (Map.Entry<Resource, Integer> entry : offer.getRequesting().entrySet()) {
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if (count <= 0) continue;
      playerB.takeResource(resource, count);
      playerA.giveResource(resource, count);
    }

    publishResources(playerA);
    publishResources(playerB);

    log.info("exchangePlayerConfirm player {} confirmed player {}'s acception for offer {}", playerId, acceptingPlayerId, offerId);

    cancelOffer(offerId);
    activeOffers.remove(offerId);
  }

  public void exchangePlayerCancel(String offerId, String playerId) {
    PlayerExchangeOffer offer = activeOffers.get(offerId);
    if (offer == null) return;
    if (!offer.getFromPlayerId().equals(playerId)) return;

    log.info("exchangePlayerCancel offer {} canceled by player {}", offerId, playerId);

    cancelOffer(offerId);
    activeOffers.remove(offerId);
  }

  public void cancelAllOffers(){
    log.info("clearing all active exchange player offers");
    for (String offerId : activeOffers.keySet()) {
      cancelOffer(offerId);
    }
    activeOffers.clear();
  }

  private void cancelOffer(String offerId) {
    for (Player player : gameState.getPlayers().values()) {
      messagingTemplate.convertAndSend("/topic/player/" + player.getId() + "/exchange-done", new ExchangeCancelResponse(offerId));
    }
  }

  private boolean validExchangeResources(Map<Resource, Integer> offering, Map<Resource, Integer> requesting) {
    if (offering == null || requesting == null) {
      log.error("exchange resources cannot be null");
      return false;
    }

    int totalOffered = totalExchangeCount(offering, "offering");
    if (totalOffered < 0) {
      return false;
    }

    int totalRequested = totalExchangeCount(requesting, "requesting");
    if (totalRequested < 0) {
      return false;
    }

    if (totalOffered == 0 || totalRequested == 0) {
      log.error("exchange must include offered and requested resources");
      return false;
    }

    return true;
  }

  private int totalExchangeCount(Map<Resource, Integer> resources, String side) {
    int total = 0;
    for (Map.Entry<Resource, Integer> entry : resources.entrySet()) {
      Resource resource = entry.getKey();
      Integer count = entry.getValue();
      if (resource == null || count == null) {
        log.error("exchange {} contains null resource or count", side);
        return -1;
      }
      if (!RESOURCE_CARDS.contains(resource)) {
        log.error("exchange {} contains non-tradable resource: {}", side, resource);
        return -1;
      }
      if (count < 0) {
        log.error("exchange {} contains negative count: resource {} - {} count", side, resource, count);
        return -1;
      }
      total += count;
    }
    return total;
  }

  private boolean exchangesSameResource(Map<Resource, Integer> offering, Map<Resource, Integer> requesting) {
    for(Map.Entry<Resource, Integer> entry : offering.entrySet()){
      Resource resource = entry.getKey();
      int count = entry.getValue();
      if(count > 0 && requesting.getOrDefault(resource, 0) > 0){
        log.error("offering and requesting same resource: {} not allowed", resource);
        return true;
      }
    }
    return false;
  }

  private int getPortRationForResource(Resource resource, Set<Port.PortType> playerPortTypes){
    Port.PortType portForResource = resourceToPortType(resource);
    if(portForResource != null && playerPortTypes.contains(portForResource)){
      return 2;
    }
    if(playerPortTypes.contains(Port.PortType.THREE)){
      return 3;
    }
    return -1;
  }

  private Port.PortType resourceToPortType(Resource resource){
    return switch (resource){
      case WOOD -> Port.PortType.WOOD;
      case STONE -> Port.PortType.STONE;
      case BRICK -> Port.PortType.BRICK;
      case SHEEP -> Port.PortType.SHEEP;
      case WHEAT -> Port.PortType.WHEAT;
      default -> null;
    };
  }

  private Set<Port.PortType> getPlayerPortTypes(Player player) {
    Set<Port.PortType> result = new HashSet<>();
    Vertex[][] vertices = this.board.getVertexMatrix();
    for(Vertex[] vertexRow: vertices){
      for(Vertex vertex: vertexRow){
        if(vertex.getPort() == null) continue;
        if(vertex.getHouse() == null) continue;
        if(!player.getId().equals(vertex.getHouse().getOwner().getId())) continue;
        result.add(vertex.getPort().getPortType());
      }
    }
    return result;
  }

  public void buildHouse(int row, int col, String playerId) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return;
    }

    if(!canBuildHouse(row, col, playerId)){
      return;
    }

    Vertex vertex = this.board.getVertexAt(row, col);
    int cycles = this.gameState.getCycle();

    if(cycles<2){
      log.info("ending setup house action during cycle {}", cycles);
      boolean ans = this.gameState.getCurrentTurn().endCurrentEvent(
        new GameStep(TurnPhase.HOUSE_ACTION, new HouseAction.HouseMetaData(row,col))
      );
      
      if(ans){
        if(!player.getBuildingBank().takeHouse()){
          log.error("player {} has no settlements left", playerId);
          return;
        }
        publishBuildingBank(player);
        House newHouse = new House(row, col, player, House.HouseType.SMALL);
        vertex.setHouse(newHouse);
        player.incPoints(1);
        gameLogService.record("HOUSE_BUILT", player.getName() + " placed a settlement", player.getId());
      }
      publishBoard();
      return;
    }

    log.info("house built on vertex[{}][{}] by player {}", row, col, playerId);
    if(!player.getBuildingBank().takeHouse()){
      log.error("player {} has no settlements left", playerId);
      return;
    }
    publishBuildingBank(player);
    House newHouse = new House(row, col, player, House.HouseType.SMALL); // TODO
    vertex.setHouse(newHouse);
    player.incPoints(1);
    publishBoard();
    gameLogService.record("HOUSE_BUILT", player.getName() + " built a settlement", player.getId());
  }

  public boolean canBuildHouse(int row, int col, String playerId) {
    return canBuildHouse(row, col, playerId, true);
  }

  private boolean canBuildHouse(int row, int col, String playerId, boolean logErrors) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return false;
    }
    if(this.board == null || !vertexInBounds(row, col)){
      if(logErrors) log.error("vertex[{}][{}] is out of bounds", row, col);
      return false;
    }

    Vertex vertex = this.board.getVertexAt(row, col);
    if(vertex.getHouse() != null){
      if(logErrors) log.error("house already exists on vertex[{}][{}]", row, col);
      return false;
    }
    if(vertexHasHousesNear(row, col)){
      if(logErrors) log.error("house already exists near vertex[{}][{}]", row, col);
      return false;
    }

    if(this.gameState.getCycle() >= 2 && !vertexOwnsRoadNear(row, col, playerId)){
      if(logErrors) log.error("does not own road around vertex[{}][{}]", row, col);
      return false;
    }
    if(!player.getBuildingBank().hasHouse()){
      if(logErrors) log.error("player {} has no settlements left", playerId);
      return false;
    }

    return true;
  }

  public HouseAction.RandomHouseData buildHouseAtRandomLocation(String playerId) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return new HouseAction.RandomHouseData(this.board, -1, -1);
    }

    List<Vertex> possibleVertices = new ArrayList<>();
    Vertex[][] vertices = this.board.getVertexMatrix();

    for(int row = 0; row < vertices.length; row++){
      for(int col = 0; col < vertices[row].length; col++){
        Vertex vertex = vertices[row][col];
        if(vertex.getHouse() == null && !vertexHasHousesNear(row, col)){
          possibleVertices.add(vertex);
        }
      }
    }

    if(possibleVertices.isEmpty()){
      log.error("no available random location for house");
      return new HouseAction.RandomHouseData(this.board, -1, -1);
    }
    if(!player.getBuildingBank().hasHouse()){
      log.error("player {} has no settlements left", playerId);
      return new HouseAction.RandomHouseData(this.board, -1, -1);
    }

    Vertex randomVertex = possibleVertices.get(new Random().nextInt(possibleVertices.size()));
    if(!player.getBuildingBank().takeHouse()){
      log.error("player {} has no settlements left", playerId);
      return new HouseAction.RandomHouseData(this.board, -1, -1);
    }
    publishBuildingBank(player);
    House newHouse = new House(randomVertex.getRow(), randomVertex.getCol(), player, House.HouseType.SMALL);
    randomVertex.setHouse(newHouse);
    player.incPoints(1);
    gameLogService.record("HOUSE_BUILT", player.getName() + " placed a settlement", player.getId());

    return new HouseAction.RandomHouseData(this.board, randomVertex.getRow(), randomVertex.getCol());
  }

  private boolean vertexOwnsRoadNear(int row, int col, String playerId) {
    List<Edge> neighEdges = getVertexEdges(row, col);
    for(Edge edge : neighEdges){
      if(edge.getRoad() != null && playerId.equals(edge.getRoad().getOwner().getId())) return true;
    }
    return false;
  }

  private boolean vertexHasHousesNear(int row, int col){
    List<Vertex> neighVertices = new ArrayList<>();

    List<Edge> neighEdges = getVertexEdges(row, col);
    for(Edge currEdge : neighEdges){
      List<Vertex> edgeVertices = getEdgeVertices(currEdge.getRow(), currEdge.getCol());
      for(Vertex currVertex : edgeVertices){
        if(currVertex.getRow() == row && currVertex.getCol() == col) continue;
        neighVertices.add(currVertex);
      }
    }
    for(Vertex currVertex : neighVertices){
      if(currVertex.getHouse() != null) return true;
    }
    return false;
  }


  public void upgradeHouse(int row, int col, String playerId) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return;
    }

    if(!canUpgradeHouse(row, col, playerId)){
      return;
    }

    Vertex vertex = this.board.getVertexAt(row, col);
    if(!player.getBuildingBank().takeUpgradeAndReturnHouse()){
      log.error("player {} has no city upgrades left", playerId);
      return;
    }
    publishBuildingBank(player);
    House newHouse = new House(row, col, vertex.getHouse().getOwner(), House.HouseType.BIG); // TODO
    vertex.setHouse(newHouse);
    player.incPoints(1);
    publishBoard();
    gameLogService.record("HOUSE_UPGRADED", player.getName() + " upgraded a settlement to a city", player.getId());
  }

  public boolean canUpgradeHouse(int row, int col, String playerId) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return false;
    }
    if(this.board == null || !vertexInBounds(row, col)){
      log.error("vertex[{}][{}] is out of bounds", row, col);
      return false;
    }

    Vertex vertex = this.board.getVertexAt(row, col);
    return vertex.getHouse() != null
        && player.getId().equals(vertex.getHouse().getOwner().getId())
        && vertex.getHouse().getHouseType() == House.HouseType.SMALL
        && player.getBuildingBank().hasUpgrade();
  }


  public void buildRoad(int row, int col, String playerId) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return;
    }

    if(!canBuildRoad(row, col, playerId)){
      return;
    }

    if(this.gameState.getCurrentPhase() == TurnPhase.ROAD_ACTION){
      log.info("ending road action for edge[{}][{}] by player {}", row, col, playerId);
      boolean ans = this.gameState.getCurrentTurn().endCurrentEvent(
        new GameStep(TurnPhase.ROAD_ACTION, new RoadAction.RoadMetaData(row, col)));
      
      if(ans==false){
        return;
      }
    }

    log.info("road built on edge[{}][{}] by player {}", row, col, playerId);
    if(!player.getBuildingBank().takeRoad()){
      log.error("player {} has no roads left", playerId);
      return;
    }
    publishBuildingBank(player);
    Edge edge = this.board.getEdgeAt(row, col);
    Road newRoad = new Road(row, col, player);
    edge.setRoad(newRoad);
    publishBoard();
    gameLogService.record("ROAD_BUILT", player.getName() + " built a road", player.getId());
  }

  public boolean canBuildRoad(int row, int col, String playerId) {
    return canBuildRoad(row, col, playerId, true);
  }

  private boolean canBuildRoad(int row, int col, String playerId, boolean logErrors) {
    if(this.board == null || !edgeInBounds(row, col)){
      if(logErrors) log.error("edge[{}][{}] is out of bounds", row, col);
      return false;
    }

    Edge edge = this.board.getEdgeAt(row, col);
    if(edge.getRoad() != null){
      if(logErrors) log.error("road already exists on edge[{}][{}]", row, col);
      return false;
    }
    if(!edgeOwnsHouseNear(row, col, playerId) && !edgeOwnsRoadNear(row, col, playerId)){
      if(logErrors) log.error("does not own house or road around edge[{}][{}]", row, col);
      return false;
    }
    Player player = gameState.getPlayers().get(playerId);
    if(player == null || !player.getBuildingBank().hasRoad()){
      if(logErrors) log.error("player {} has no roads left", playerId);
      return false;
    }

    return true;
  }

  public Board buildRoadAtRandomLocationNearVertex(int vertexRow, int vertexCol, String playerId) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return this.board;
    }

    List<Edge> possibleEdges = new ArrayList<>();
    List<Edge> vertexEdges = getVertexEdges(vertexRow, vertexCol);

    for(Edge edge : vertexEdges){
      if(edge.getRoad() == null){
        possibleEdges.add(edge);
      }
    }

    if(possibleEdges.isEmpty()){
      log.error("no available random road location near vertex[{}][{}]", vertexRow, vertexCol);
      return this.board;
    }
    if(!player.getBuildingBank().hasRoad()){
      log.error("player {} has no roads left", playerId);
      return this.board;
    }

    Edge randomEdge = possibleEdges.get(new Random().nextInt(possibleEdges.size()));
    if(!player.getBuildingBank().takeRoad()){
      log.error("player {} has no roads left", playerId);
      return this.board;
    }
    publishBuildingBank(player);
    Road newRoad = new Road(randomEdge.getRow(), randomEdge.getCol(), player);
    randomEdge.setRoad(newRoad);
    gameLogService.record("ROAD_BUILT", player.getName() + " placed a road", player.getId());

    return this.board;
  }

  public Board buildRoadAtRandomContinuation(String playerId) {
    Player player = getCurrentTurnPlayer(playerId);
    if(player == null){
      return this.board;
    }

    List<Edge> possibleEdges = new ArrayList<>();
    Edge[][] edges = this.board.getEdgeMatrix();

    for(int row = 0; row < edges.length; row++){
      for(int col = 0; col < edges[row].length; col++){
        if(canBuildRoad(row, col, playerId, false)){
          possibleEdges.add(edges[row][col]);
        }
      }
    }

    if(possibleEdges.isEmpty()){
      log.error("no available random road continuation for player {}", playerId);
      return this.board;
    }
    if(!player.getBuildingBank().hasRoad()){
      log.error("player {} has no roads left", playerId);
      return this.board;
    }

    Edge randomEdge = possibleEdges.get(new Random().nextInt(possibleEdges.size()));
    if(!player.getBuildingBank().takeRoad()){
      log.error("player {} has no roads left", playerId);
      return this.board;
    }
    publishBuildingBank(player);
    Road newRoad = new Road(randomEdge.getRow(), randomEdge.getCol(), player);
    randomEdge.setRoad(newRoad);

    return this.board;
  }

  private void addGainedResource(
      Map<String, Map<Resource, Integer>> gainedResourcesByPlayer,
      String playerId,
      Resource resource,
      int count
  ) {
    if(playerId == null || resource == null || count <= 0){
      return;
    }

    Map<Resource, Integer> resources = gainedResourcesByPlayer.computeIfAbsent(playerId, key -> new HashMap<>());
    resources.put(resource, resources.getOrDefault(resource, 0) + count);
  }

  private void logResourceGains(Map<String, Map<Resource, Integer>> gainedResourcesByPlayer) {
    if(gainedResourcesByPlayer.isEmpty()){
      return;
    }

    List<String> gains = new ArrayList<>();
    for(String playerId : sortedPlayerIds(gainedResourcesByPlayer)){
      Player player = gameState.getPlayers().get(playerId);
      if(player == null){
        continue;
      }

      String resourceText = formatResources(gainedResourcesByPlayer.get(playerId));
      if(resourceText.isBlank()){
        continue;
      }
      gains.add(player.getName() + " received " + resourceText);
    }

    if(gains.isEmpty()){
      return;
    }
    gameLogService.record(
        "RESOURCE_GAINED",
        String.join("; ", gains)
    );
  }

  private List<String> sortedPlayerIds(Map<String, Map<Resource, Integer>> gainedResourcesByPlayer) {
    List<String> playerIds = new ArrayList<>(gainedResourcesByPlayer.keySet());
    playerIds.sort(Comparator.comparing(playerId -> {
      Player player = gameState.getPlayers().get(playerId);
      return player == null ? playerId : player.getName();
    }));
    return playerIds;
  }

  private String formatResources(Map<Resource, Integer> resources) {
    List<String> parts = new ArrayList<>();
    for(Resource resource : List.of(Resource.WOOD, Resource.BRICK, Resource.WHEAT, Resource.SHEEP, Resource.STONE)){
      int count = resources.getOrDefault(resource, 0);
      if(count > 0){
        parts.add(count + " " + formatResource(resource));
      }
    }
    return String.join(", ", parts);
  }

  private String formatResource(Resource resource) {
    return resource.name().toLowerCase();
  }

  public boolean edgeIsNearVertex(int edgeRow, int edgeCol, int vertexRow, int vertexCol) {
    List<Edge> vertexEdges = getVertexEdges(vertexRow, vertexCol);

    for(Edge edge : vertexEdges){
      if(edge.getRow() == edgeRow && edge.getCol() == edgeCol){
        return true;
      }
    }

    return false;
  }

  private boolean edgeOwnsRoadNear(int row, int col, String playerId) {
    List<Vertex> neighVertices = getEdgeVertices(row, col);
    for(Vertex currVertex : neighVertices){
      if(currVertex.getHouse() != null && !playerId.equals(currVertex.getHouse().getOwner().getId())) continue;
      List<Edge> vertexEdges = getVertexEdges(currVertex.getRow(), currVertex.getCol());
      for(Edge currEdge : vertexEdges){
        if(currEdge.getRow() == row && currEdge.getCol() == col) continue;
        if(currEdge.getRoad() != null && playerId.equals(currEdge.getRoad().getOwner().getId())) return true;
      }
    }
    return false;
  }

  private List<Edge> getVertexEdges(int row, int col){
    List<Edge> result =  new ArrayList<>();

    Edge[][] edges = this.board.getEdgeMatrix();
    if(row % 2 == 0){
      if(edgeInBounds(row - 1, col)) result.add(edges[row - 1][col]);
      if(edgeInBounds(row, col*2)) result.add(edges[row][col*2]);
      int dy = row < 6 ? 1 : -1;
      if(edgeInBounds(row, col*2 + dy)) result.add(edges[row][col*2 + dy]);
    }else{
      if(edgeInBounds(row, col)) result.add(edges[row][col]);
      if(edgeInBounds(row - 1, col*2)) result.add(edges[row - 1][col*2]);
      int dy = row < 6 ? -1 : 1;
      if(edgeInBounds(row - 1, col*2 + dy)) result.add(edges[row - 1][col*2 + dy]);
    }

    return result;
  }

  private boolean edgeInBounds(int row, int col){
    Edge[][] edges = this.board.getEdgeMatrix();
    return row >= 0 && row < edges.length && col >= 0 && col < edges[row].length;
  }

  private boolean edgeOwnsHouseNear(int row, int col, String playerId) {
    List<Vertex> neighVertices = getEdgeVertices(row, col);
    for(Vertex currVertex : neighVertices){
      if(currVertex.getHouse() != null && playerId.equals(currVertex.getHouse().getOwner().getId())) return true;
    }
    return false;
  }

  private List<Vertex> getEdgeVertices(int row, int col){
    Vertex[][] vertices = this.board.getVertexMatrix();
    List<Vertex> result = new ArrayList<>();

    if(row % 2 == 0) {
      int c1 = 0;
      int c2 = 0;
      if(col % 2 == 0){
        c1 = col/2;
        c2 = col/2;
      }else if(row < 6){
        c1 = col/2;
        c2 = col/2 + 1;
      }else{
        c1 = col/2 + 1;
        c2 = col/2;
      }
      if(vertexInBounds(row, c1)) result.add(vertices[row][c1]);
      if(vertexInBounds(row + 1, c2)) result.add(vertices[row + 1][c2]);

    }else{
      if(vertexInBounds(row, col)) result.add(vertices[row][col]);
      if(vertexInBounds(row + 1, col)) result.add(vertices[row + 1][col]);
    }

    return result;
  }

  private boolean vertexInBounds(int row, int col){
    Vertex[][] vertices = this.board.getVertexMatrix();
    return row >= 0 && row < vertices.length && col >= 0 && col < vertices[row].length;
  }

  private boolean hexInBounds(int row, int col){
    if(this.board == null){
      return false;
    }

    Hex[][] hexes = this.board.getHexMatrix();
    return row >= 0 && row < hexes.length && col >= 0 && col < hexes[row].length;
  }

  private Hex getDesertHex(){
    if(this.board == null){
      return null;
    }

    Hex[][] hexes = this.board.getHexMatrix();
    for(Hex[] hexRow : hexes){
      for(Hex hex : hexRow){
        if(hex.getResource() == Resource.DESERT){
          return hex;
        }
      }
    }
    return null;
  }

  private void placeRobberOnDesert(Hex[][] hexes){
    for(int row = 0; row < hexes.length; row++){
      for(int col = 0; col < hexes[row].length; col++){
        if(hexes[row][col].getResource() == Resource.DESERT){
          hexes[row][col].setRobber(new Robber(row, col));
          return;
        }
      }
    }
  }


  public void initBoard(){
    if(this.board != null){
      publishBoard();
      publishBankResources();
      return;
    }
    Vertex[][] vertices = buildVertexMatrix();
    Edge[][] edges = buildEdgeMatrix();
    Hex[][] hexes = buildHexMatrix();

    
    placeRobberOnDesert(hexes);
    this.board = new Board(vertices, edges, hexes);
    publishBoard();
    this.resourceBank = new ResourceBank(BoardConstants.INITIAL_RESOURCE_BANK);
    publishBankResources();
  }

  private Vertex[][] buildVertexMatrix() {
    Vertex[][] vertices = new Vertex[BoardConstants.VERTEX_ROW_COUNTS.length][];
    for (int row = 0; row < BoardConstants.VERTEX_ROW_COUNTS.length; row++) {
      vertices[row] = new Vertex[BoardConstants.VERTEX_ROW_COUNTS[row]];
      for (int col = 0; col < BoardConstants.VERTEX_ROW_COUNTS[row]; col++) {
        vertices[row][col] = new Vertex(row, col);
      }
    }
    assignPorts(vertices);
    return vertices;
  }

  private void assignPorts(Vertex[][] vertices) {
    List<Port.PortType> ports = new ArrayList<>(List.of(BoardConstants.PORTS));
    Collections.shuffle(ports);
    for(int[] portVertices: BoardConstants.PORT_VERTICES){
      Port port = new Port(ports.removeLast());
      int v1Row = portVertices[0];
      int v1Col = portVertices[1];
      vertices[v1Row][v1Col].setPort(port);

      int v2Row = portVertices[2];
      int v2Col = portVertices[3];
      vertices[v2Row][v2Col].setPort(port);
    }
  }

  private Edge[][] buildEdgeMatrix() {
    Edge[][] edges = new Edge[BoardConstants.EDGE_ROW_COUNTS.length][];
    for (int row = 0; row < BoardConstants.EDGE_ROW_COUNTS.length; row++) {
      edges[row] = new Edge[BoardConstants.EDGE_ROW_COUNTS[row]];
      for (int col = 0; col < BoardConstants.EDGE_ROW_COUNTS[row]; col++) {
        edges[row][col] = new Edge(row, col);
      }
    }
    return edges;
  }

  private Hex[][] buildHexMatrix() {
    Hex[][] hexes = new Hex[BoardConstants.HEX_ROW_COUNTS.length][];
    List<Resource> resources = getResourceList();
    int resourceIndex = 0;
    for (int row = 0; row < BoardConstants.HEX_ROW_COUNTS.length; row++) {
      hexes[row] = new Hex[BoardConstants.HEX_ROW_COUNTS[row]];
      for (int col = 0; col < BoardConstants.HEX_ROW_COUNTS[row]; col++) {
        hexes[row][col] = new Hex(row, col, resources.get(resourceIndex++));
      }
    }
    assignHexDiceNumbers(hexes);
    return hexes;
  }

  private void assignHexDiceNumbers(Hex[][] hexes) {
    int row = 0;
    int col = 0;
    List<Integer> numbers = new ArrayList<>(BoardConstants.HEX_NUMBERS);
    Collections.shuffle(numbers);
    rec(row, col, hexes, numbers);
  }

  private boolean rec(int row, int col, Hex[][] hexes, List<Integer> numbers) {
    if(row == hexes.length){
      return true;
    }
    Hex currHex = hexes[row][col];
    int currRow = row;
    int currCol = col;

    col++;
    if(col == hexes[row].length) {
      col = 0;
      row++;
    }
    if(currHex.getResource().equals(Resource.DESERT)){
      return rec(row, col, hexes, numbers);
    }

    for(int i = 0; i < numbers.size(); i++){
      int currNumber = numbers.get(i);
      if(currNumber == -1) continue;
      if(currNumber == 6 || currNumber == 8){
        if(hasBadNeighbours(hexes, currRow, currCol)) continue;
      }
      numbers.set(i, -1);
      currHex.setDiceNumber(currNumber);
      if(rec(row, col, hexes, numbers)) return true;
      currHex.setDiceNumber(0);
      numbers.set(i, currNumber);
    }
    return false;
  }

  private boolean hasBadNeighbours(Hex[][] hexes, int currRow, int currCol){
    if(currCol > 0){
      int nDiceNumber = hexes[currRow][currCol - 1].getDiceNumber();
      if(nDiceNumber == 6 || nDiceNumber == 8) return true;
    }
    if(currRow > 0){
      if(currCol < hexes[currRow - 1].length){
        int nDiceNumber = hexes[currRow - 1][currCol].getDiceNumber();
        if(nDiceNumber == 6 || nDiceNumber == 8) return true;
      }

      int dx = (hexes[currRow - 1].length < hexes[currRow].length) ? -1 : 1;
      int nRow = currRow - 1;
      int nCol = currCol + dx;
      if(nCol >= 0 && nCol < hexes[nRow].length) {
        int nDiceNumber = hexes[nRow][nCol].getDiceNumber();
        if(nDiceNumber == 6 || nDiceNumber == 8) return true;
      }
    }
    return false;
  }

  private List<Resource> getResourceList(){
    List<Resource> resources = new ArrayList<>();
    for(Map.Entry<Resource, Integer> entry : BoardConstants.HEX_RESOURCES.entrySet()){
      Resource resource = entry.getKey();
      int count = entry.getValue();
      for(int i = 0; i < count; i++){
        resources.add(resource);
      }
    }
    Collections.shuffle(resources);
    return resources;
  }

}
