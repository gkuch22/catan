import type {Client} from "@stomp/stompjs";
import {useEffect, useState} from "react";
import type {CSSProperties, MouseEvent} from "react";
import {createPortal} from "react-dom";
import "./DevPanel.css";
import {useDevCards, useResources} from "../hooks.ts";
import {DevCard} from "../GeneralTypes.ts";
import type {DevCard as DevCardType, TurnPhase} from "../GeneralTypes.ts";
import {UseDevCardRequest} from "./messages/requests/UseDevCardRequest.ts";
import {
  DROP_CARDS_TOPIC_URL,
  GAME_BUY_DEV_CARD,
  EVENT_TOPIC_URL,
  GAME_DROP_CARDS,
  GAME_SYNC,
  GAME_TOPIC_URL,
  GAME_MONOPOLY_RESOURCE,
  GAME_KNIGHT_TAKE_RESOURCE,
  GAME_USE_DEV_CARD,
  GAME_YEAR_OF_PLENTY_RESOURCES,
  KNIGHT_TAKE_RESOURCE_TOPIC_SUFFIX,
  MONOPOLY_DEV_CARD_TOPIC_URL,
  PLAYER_SYNC_TOPIC_SUFFIX,
  YEAR_OF_PLENTY_DEV_CARD_TOPIC_SUFFIX,
} from "../control_pannel/GameConfig.ts";
import type {Resource} from "../board/types.ts";
import {resourceToResourceCardImage} from "../board/mappings.ts";
import {MonopolyResourceRequest} from "./messages/requests/MonopolyResourceRequest.ts";
import {YearOfPlentyResourceRequest} from "./messages/requests/YearOfPlentyResourceRequest.ts";
import {KnightTakeResourceRequest} from "./messages/requests/KnightTakeResourceRequest.ts";
import {DropCardsRequest} from "./messages/requests/DropCardsRequest.ts";
import {BuyDevCardRequest} from "./messages/requests/BuyDevCardRequest.ts";
import {EventType} from "../control_pannel/messages/responses/EventType.ts";
import { applyTurnSnapshot, getTurnRequestMetadata } from "../turnSnapshot.ts";
import type { GameSyncResponse } from "../control_pannel/messages/responses/GameSyncResponse.ts";
import knightCardImage from "../assets/dev/knight.svg";
import victoryPointCardImage from "../assets/dev/victory_point.svg";
import roadBuildingCardImage from "../assets/dev/road_building.svg";
import monopolyCardImage from "../assets/dev/monopoly.svg";
import yearOfPlentyCardImage from "../assets/dev/year_of_planty.svg";
import devCardBackImage from "../assets/dev/card_back.svg";

const MONOPOLY_RESOURCES: Resource[] = ["WOOD", "STONE", "WHEAT", "BRICK", "SHEEP"];
const ACTION_PHASES = new Set<TurnPhase>([
  "MONOPOLY_ACTION",
  "YEAR_OF_PLENTY_ACTION",
  "DROP_CARDS_ACTION",
  "KNIGHT_TAKE_RESOURCE_ACTION",
]);

type PriceItem = {
  resource: Exclude<Resource, "DESERT">;
  count: number;
};

const DEV_CARD_PRICE: PriceItem[] = [
  { resource: "WHEAT", count: 1 },
  { resource: "STONE", count: 1 },
  { resource: "SHEEP", count: 1 },
];

const devCardToImage = new Map<DevCardType, string>([
  [DevCard.KNIGHT, knightCardImage],
  [DevCard.VICTORY_POINT, victoryPointCardImage],
  [DevCard.ROAD_BUILDING, roadBuildingCardImage],
  [DevCard.MONOPOLY, monopolyCardImage],
  [DevCard.YEAR_OF_PLENTY, yearOfPlentyCardImage],
]);

const devCardDescriptions = new Map<DevCardType, string>([
  [DevCard.KNIGHT, "Move the robber, then steal one random resource from a nearby player."],
  [DevCard.ROAD_BUILDING, "Build two roads for free."],
  [DevCard.MONOPOLY, "Choose one resource. Every other player gives you all cards of that type."],
  [DevCard.YEAR_OF_PLENTY, "Take any two resources from the bank."],
  [DevCard.VICTORY_POINT, "Adds one victory point. This card is kept revealed by your score."],
]);

function labelDevCard(devCard: DevCardType) {
  return devCard
    .split("_")
    .map((word) => word.charAt(0) + word.slice(1).toLowerCase())
    .join(" ");
}

function PricePopover({ price }: { price: PriceItem[] }) {
  const expandedPrice = price.flatMap((item) => Array.from({ length: item.count }, () => item.resource));

  return (
    <div className="price-popover" aria-hidden="true">
      {expandedPrice.map((resource, index) => (
        <span key={`${resource}-${index}`} className="price-popover-item">
          <img
            className="price-popover-image"
            src={resourceToResourceCardImage.get(resource)}
            alt=""
          />
        </span>
      ))}
    </div>
  );
}

interface DevPanelProps {
  client: Client | null;
}

export default function DevPanel({ client }: DevPanelProps) {
  const devCards = useDevCards(client);
  const resources = useResources(client);
  const [selectedDevCard, setSelectedDevCard] = useState<DevCardType | null>(null);
  const [devCardConfirmPosition, setDevCardConfirmPosition] = useState<{ left: number; top: number } | null>(null);
  const [monopolyPromptOpen, setMonopolyPromptOpen] = useState(false);
  const [yearOfPlentyPromptOpen, setYearOfPlentyPromptOpen] = useState(false);
  const [yearOfPlentyResources, setYearOfPlentyResources] = useState<Resource[]>([]);
  const [dropCardsPromptOpen, setDropCardsPromptOpen] = useState(false);
  const [dropCardsResources, setDropCardsResources] = useState<Resource[]>([]);
  const [knightTargetPlayerIds, setKnightTargetPlayerIds] = useState<string[]>([]);

  const filteredDevCards: [DevCardType, number][] = [];

  for (const [devCard, count] of Object.entries(devCards)) {
    if (count > 0) filteredDevCards.push([devCard as DevCardType, count]);
  }

  const resourceCount = (resource: Resource) => resources[resource] ?? 0;
  const totalResourceCards = MONOPOLY_RESOURCES.reduce((total, resource) => total + resourceCount(resource), 0);
  const dropCardsTargetCount = Math.floor(totalResourceCards / 2);
  const selectedResourceCounts = (selectedResources: Resource[]) => MONOPOLY_RESOURCES
    .map((resource) => ({
      resource,
      count: selectedResources.filter((selectedResource) => selectedResource === resource).length,
    }))
    .filter(({ count }) => count > 0);

  const closeActionPrompts = () => {
    setSelectedDevCard(null);
    setDevCardConfirmPosition(null);
    setMonopolyPromptOpen(false);
    setYearOfPlentyPromptOpen(false);
    setYearOfPlentyResources([]);
    setDropCardsPromptOpen(false);
    setDropCardsResources([]);
    setKnightTargetPlayerIds([]);
  };

  const closePromptsExcept = (turnPhase: TurnPhase | null | undefined) => {
    setSelectedDevCard(null);
    setDevCardConfirmPosition(null);

    if (turnPhase !== "MONOPOLY_ACTION") {
      setMonopolyPromptOpen(false);
    }

    if (turnPhase !== "YEAR_OF_PLENTY_ACTION") {
      setYearOfPlentyPromptOpen(false);
      setYearOfPlentyResources([]);
    }

    if (turnPhase !== "DROP_CARDS_ACTION") {
      setDropCardsPromptOpen(false);
      setDropCardsResources([]);
    }

    if (turnPhase !== "KNIGHT_TAKE_RESOURCE_ACTION") {
      setKnightTargetPlayerIds([]);
    }
  };

  const applySyncPromptState = (event: GameSyncResponse) => {
    const playerId = localStorage.getItem("playerId") ?? "";
    if (!playerId) return;

    if (!applyTurnSnapshot(event)) return;

    const actionData = event.syncData?.actionData;
    const currentPlayerOwnsAction = event.currentPlayerId === playerId;

    if (event.turnPhase === "MONOPOLY_ACTION") {
      closePromptsExcept("MONOPOLY_ACTION");
      setMonopolyPromptOpen(currentPlayerOwnsAction);
      return;
    }

    if (event.turnPhase === "YEAR_OF_PLENTY_ACTION") {
      closePromptsExcept("YEAR_OF_PLENTY_ACTION");
      setYearOfPlentyResources([]);
      setYearOfPlentyPromptOpen(currentPlayerOwnsAction);
      return;
    }

    if (event.turnPhase === "DROP_CARDS_ACTION") {
      const eligiblePlayerIds = actionData?.eligiblePlayerIds ?? [];
      const submittedPlayerIds = actionData?.submittedPlayerIds ?? [];
      const shouldDropCards = eligiblePlayerIds.includes(playerId) && !submittedPlayerIds.includes(playerId);

      closePromptsExcept("DROP_CARDS_ACTION");
      setDropCardsResources([]);
      setDropCardsPromptOpen(shouldDropCards);
      return;
    }

    if (event.turnPhase === "KNIGHT_TAKE_RESOURCE_ACTION") {
      const targetPlayerIds = actionData?.targetPlayerIds ?? [];

      closePromptsExcept("KNIGHT_TAKE_RESOURCE_ACTION");
      setKnightTargetPlayerIds(currentPlayerOwnsAction ? targetPlayerIds : []);
      return;
    }

    closePromptsExcept(event.turnPhase);
  };

  useEffect(() => {
    if (!client) return;

    const subscription = client.subscribe(MONOPOLY_DEV_CARD_TOPIC_URL, (msg) => {
      const event = JSON.parse(msg.body) as { currentPlayerId?: string; currentTurnId?: number; turnPhase?: TurnPhase };
      console.log(event);
      const playerId = localStorage.getItem("playerId") ?? "";

      if (event.currentPlayerId !== playerId) {
        return;
      }

      closePromptsExcept("MONOPOLY_ACTION");

      applyTurnSnapshot(event);

      setMonopolyPromptOpen(true);
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    if (!playerId) return;

    const subscription = client.subscribe(`/topic/player/${playerId}${PLAYER_SYNC_TOPIC_SUFFIX}`, (msg) => {
      const event = JSON.parse(msg.body) as GameSyncResponse;
      applySyncPromptState(event);
    });

    client.publish({
      destination: GAME_SYNC,
      body: JSON.stringify({ playerId }),
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  useEffect(() => {
    if (!client) return;

    const handleLifecycleMessage = (msg: { body: string }) => {
      const event = JSON.parse(msg.body) as {
        type?: string;
        turnPhase?: TurnPhase;
      };

      if (event.type === EventType.TURN_ADVANCED) {
        closeActionPrompts();
        return;
      }

      if (event.type === EventType.TIMER_STARTED) {
        if (event.turnPhase == null || !ACTION_PHASES.has(event.turnPhase)) {
          closeActionPrompts();
          return;
        }

        closePromptsExcept(event.turnPhase);
      }
    };

    const eventSubscription = client.subscribe(EVENT_TOPIC_URL, handleLifecycleMessage);
    const gameSubscription = client.subscribe(GAME_TOPIC_URL, handleLifecycleMessage);

    return () => {
      eventSubscription.unsubscribe();
      gameSubscription.unsubscribe();
    };
  }, [client]);

  useEffect(() => {
    if (!client) return;

    const subscription = client.subscribe(DROP_CARDS_TOPIC_URL, (msg) => {
      const event = JSON.parse(msg.body) as {
        currentTurnId?: number;
        turnPhase?: TurnPhase;
        playerIds?: string[];
      };
      const playerId = localStorage.getItem("playerId") ?? "";

      if (!playerId || !(event.playerIds ?? []).includes(playerId)) {
        setDropCardsPromptOpen(false);
        setDropCardsResources([]);
        return;
      }

      closePromptsExcept("DROP_CARDS_ACTION");

      applyTurnSnapshot(event);

      setDropCardsResources([]);
      setDropCardsPromptOpen(true);
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    if (!playerId) return;

    const subscription = client.subscribe(`/topic/player/${playerId}${KNIGHT_TAKE_RESOURCE_TOPIC_SUFFIX}`, (msg) => {
      const event = JSON.parse(msg.body) as {
        currentPlayerId?: string;
        currentTurnId?: number;
        turnPhase?: TurnPhase;
        targetPlayerIds?: string[];
      };

      if (event.currentPlayerId !== playerId) {
        return;
      }

      closePromptsExcept("KNIGHT_TAKE_RESOURCE_ACTION");

      applyTurnSnapshot(event);

      setKnightTargetPlayerIds(event.targetPlayerIds ?? []);
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    if (!playerId) return;

    const subscription = client.subscribe(`/topic/player/${playerId}${YEAR_OF_PLENTY_DEV_CARD_TOPIC_SUFFIX}`, (msg) => {
      const event = JSON.parse(msg.body) as { currentPlayerId?: string; currentTurnId?: number; turnPhase?: TurnPhase };

      if (event.currentPlayerId !== playerId) {
        return;
      }

      closePromptsExcept("YEAR_OF_PLENTY_ACTION");

      applyTurnSnapshot(event);

      setYearOfPlentyResources([]);
      setYearOfPlentyPromptOpen(true);
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  const rejectDevCardUse = () => {
    setSelectedDevCard(null);
    setDevCardConfirmPosition(null);
  };

  const acceptDevCardUse = () => {
    if (!client || !selectedDevCard) return;
    if (selectedDevCard === DevCard.VICTORY_POINT) {
      setSelectedDevCard(null);
      setDevCardConfirmPosition(null);
      return;
    }

    const playerId = localStorage.getItem("playerId") ?? "";
    const { turnId, turnPhase } = getTurnRequestMetadata();
    if (!turnPhase) return;

    client.publish({
      destination: GAME_USE_DEV_CARD,
      body: JSON.stringify(new UseDevCardRequest(playerId, turnId, turnPhase as TurnPhase, selectedDevCard)),
    });

    setSelectedDevCard(null);
    setDevCardConfirmPosition(null);
  };

  const selectDevCardForUse = (event: MouseEvent<HTMLButtonElement>, devCard: DevCardType) => {
    const rect = event.currentTarget.getBoundingClientRect();
    const confirmHalfWidth = 90;

    setSelectedDevCard(devCard);
    setDevCardConfirmPosition({
      left: Math.min(Math.max(rect.left + rect.width / 2, confirmHalfWidth + 8), window.innerWidth - confirmHalfWidth - 8),
      top: Math.max(rect.top - 10, 8),
    });
  };

  const buyDevCard = () => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const { turnId, turnPhase } = getTurnRequestMetadata();
    if (!playerId || !turnPhase) return;

    client.publish({
      destination: GAME_BUY_DEV_CARD,
      body: JSON.stringify(new BuyDevCardRequest(playerId, turnId, turnPhase as TurnPhase)),
    });
  };

  const selectMonopolyResource = (resource: Resource) => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const { turnId, turnPhase } = getTurnRequestMetadata();
    if (!turnPhase) return;

    client.publish({
      destination: GAME_MONOPOLY_RESOURCE,
      body: JSON.stringify(new MonopolyResourceRequest(playerId, turnId, turnPhase as TurnPhase, resource)),
    });

    setMonopolyPromptOpen(false);
  };

  const selectYearOfPlentyResource = (resource: Resource) => {
    if (yearOfPlentyResources.length < 2) {
      setYearOfPlentyResources([...yearOfPlentyResources, resource]);
    }
  };

  const unselectYearOfPlentyResource = (selectedIndex: number) => {
    setYearOfPlentyResources(yearOfPlentyResources.filter((_, index) => index !== selectedIndex));
  };

  const unselectOneYearOfPlentyResource = (resource: Resource) => {
    const resourceIndex = yearOfPlentyResources.findIndex((selectedResource) => selectedResource === resource);
    if (resourceIndex < 0) return;

    unselectYearOfPlentyResource(resourceIndex);
  };

  const submitYearOfPlentyResources = () => {
    if (!client || yearOfPlentyResources.length !== 2) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const { turnId, turnPhase } = getTurnRequestMetadata();
    if (!turnPhase) return;

    client.publish({
      destination: GAME_YEAR_OF_PLENTY_RESOURCES,
      body: JSON.stringify(new YearOfPlentyResourceRequest(playerId, turnId, turnPhase as TurnPhase, yearOfPlentyResources)),
    });

    setYearOfPlentyPromptOpen(false);
    setYearOfPlentyResources([]);
  };

  const selectDropCardResource = (resource: Resource) => {
    const selectedCount = dropCardsResources.filter((selectedResource) => selectedResource === resource).length;

    if (selectedCount >= resourceCount(resource) || dropCardsResources.length >= dropCardsTargetCount) {
      return;
    }

    setDropCardsResources([...dropCardsResources, resource]);
  };

  const unselectDropCardResource = (selectedIndex: number) => {
    setDropCardsResources(dropCardsResources.filter((_, index) => index !== selectedIndex));
  };

  const unselectOneDropCardResource = (resource: Resource) => {
    const resourceIndex = dropCardsResources.findIndex((selectedResource) => selectedResource === resource);
    if (resourceIndex < 0) return;

    unselectDropCardResource(resourceIndex);
  };

  const submitDropCardsResources = () => {
    if (!client || dropCardsResources.length !== dropCardsTargetCount || totalResourceCards < 8) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const { turnId, turnPhase } = getTurnRequestMetadata();
    if (!turnPhase) return;

    client.publish({
      destination: GAME_DROP_CARDS,
      body: JSON.stringify(new DropCardsRequest(playerId, turnId, turnPhase as TurnPhase, dropCardsResources)),
    });

    setDropCardsPromptOpen(false);
    setDropCardsResources([]);
  };

  const selectKnightTarget = (targetPlayerId: string) => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const { turnId, turnPhase } = getTurnRequestMetadata();
    if (!turnPhase) return;

    client.publish({
      destination: GAME_KNIGHT_TAKE_RESOURCE,
      body: JSON.stringify(new KnightTakeResourceRequest(playerId, turnId, turnPhase as TurnPhase, targetPlayerId)),
    });

    setKnightTargetPlayerIds([]);
  };

  if (!client && filteredDevCards.length === 0 && !monopolyPromptOpen && !yearOfPlentyPromptOpen && !dropCardsPromptOpen && knightTargetPlayerIds.length === 0) return null;

  return (
    <>
      <div className="dev-panel-shell">
        {monopolyPromptOpen && createPortal(
          <div className="monopoly-resource-picker" role="dialog" aria-label="Choose Monopoly resource">
            {MONOPOLY_RESOURCES.map((resource) => (
              <button
                key={resource}
                className="monopoly-resource-button"
                type="button"
                onClick={() => selectMonopolyResource(resource)}
                aria-label={resource}
                title={resource}
              >
                <img
                  className="monopoly-resource-image"
                  src={resourceToResourceCardImage.get(resource)}
                  alt=""
                />
              </button>
            ))}
          </div>,
          document.body
        )}

        {yearOfPlentyPromptOpen && createPortal(
          <div className="year-of-plenty-picker" role="dialog" aria-label="Choose Year of Plenty resources">
            <div className="resource-selection-stack">
              <div className="year-of-plenty-resource-grid">
                {MONOPOLY_RESOURCES.map((resource) => (
                  <button
                    key={resource}
                    className="monopoly-resource-button"
                    type="button"
                    onClick={() => selectYearOfPlentyResource(resource)}
                    disabled={yearOfPlentyResources.length >= 2}
                    aria-label={resource}
                    title={resource}
                  >
                    <img
                      className="monopoly-resource-image"
                      src={resourceToResourceCardImage.get(resource)}
                      alt=""
                    />
                  </button>
                ))}
              </div>
              <div className="selected-resource-grid selected-resource-grid--two">
                {selectedResourceCounts(yearOfPlentyResources).map(({ resource, count }) => (
                    <button
                      key={`year-of-plenty-selected-${resource}`}
                      className="selected-resource-button"
                      type="button"
                      onClick={() => unselectOneYearOfPlentyResource(resource)}
                      aria-label={resource}
                      title={resource}
                    >
                      <img
                        className="monopoly-resource-image"
                        src={resourceToResourceCardImage.get(resource)}
                        alt=""
                      />
                      {count > 1 && (
                        <span className="year-of-plenty-resource-count">
                          {count}
                        </span>
                      )}
                    </button>
                ))}
                {Array.from({ length: Math.max(0, 2 - selectedResourceCounts(yearOfPlentyResources).length) }, (_, index) => (
                  <span key={`year-of-plenty-empty-${index}`} className="selected-resource-placeholder" />
                ))}
              </div>
            </div>
            <button
              className="year-of-plenty-submit"
              type="button"
              onClick={submitYearOfPlentyResources}
              disabled={yearOfPlentyResources.length !== 2}
            >
              Submit
            </button>
          </div>,
          document.body
        )}

        {dropCardsPromptOpen && totalResourceCards >= 8 && createPortal(
          <div className="year-of-plenty-picker" role="dialog" aria-label="Drop resource cards">
            <div className="resource-selection-stack">
              <div className="year-of-plenty-resource-grid">
                {MONOPOLY_RESOURCES.map((resource) => {
                  const ownedCount = resourceCount(resource);
                  const selectedCount = dropCardsResources.filter((selectedResource) => selectedResource === resource).length;

                  return (
                    <button
                      key={resource}
                      className="monopoly-resource-button"
                      type="button"
                      onClick={() => selectDropCardResource(resource)}
                      disabled={ownedCount === 0 || selectedCount >= ownedCount || dropCardsResources.length >= dropCardsTargetCount}
                      aria-label={resource}
                      title={resource}
                    >
                      <img
                        className="monopoly-resource-image"
                        src={resourceToResourceCardImage.get(resource)}
                        alt=""
                      />
                      {ownedCount > 0 && (
                        <span className="drop-cards-owned-count">
                          {ownedCount}
                        </span>
                      )}
                      {selectedCount > 0 && (
                        <span className="year-of-plenty-resource-count">
                          {selectedCount}
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
              <div className="selected-resource-grid">
                {selectedResourceCounts(dropCardsResources).map(({ resource, count }) => (
                  <button
                    key={`drop-card-selected-${resource}`}
                    className="selected-resource-button"
                    type="button"
                    onClick={() => unselectOneDropCardResource(resource)}
                    aria-label={resource}
                    title={resource}
                  >
                    <img
                      className="monopoly-resource-image"
                      src={resourceToResourceCardImage.get(resource)}
                      alt=""
                    />
                    {count > 1 && (
                      <span className="year-of-plenty-resource-count">
                        {count}
                      </span>
                    )}
                  </button>
                ))}
                {Array.from({ length: Math.max(0, Math.min(5, dropCardsTargetCount) - selectedResourceCounts(dropCardsResources).length) }, (_, index) => (
                  <span key={`drop-card-empty-${index}`} className="selected-resource-placeholder" />
                ))}
              </div>
            </div>
            <button
              className="year-of-plenty-submit"
              type="button"
              onClick={submitDropCardsResources}
              disabled={dropCardsResources.length !== dropCardsTargetCount}
            >
              {dropCardsResources.length}/{dropCardsTargetCount}
            </button>
          </div>,
          document.body
        )}

        {knightTargetPlayerIds.length > 0 && createPortal(
          <div className="year-of-plenty-picker" role="dialog" aria-label="Choose Knight target">
            <div className="year-of-plenty-resource-grid">
              {knightTargetPlayerIds.map((targetPlayerId) => (
                <button
                  key={targetPlayerId}
                  className="dev-card-slot"
                  type="button"
                  onClick={() => selectKnightTarget(targetPlayerId)}
                  title={targetPlayerId}
                >
                  <span className="dev-card-name">{targetPlayerId}</span>
                </button>
              ))}
            </div>
          </div>,
          document.body
        )}

        {(filteredDevCards.length > 0 || client) && (
          <>
            {filteredDevCards.length > 0 && (
              <div className="dev-panel">
                {filteredDevCards.map(([devCard, count]) => (
                  <div key={devCard} className="dev-card-item">
                    <button
                        className="dev-card-slot dev-card-slot--image"
                        type="button"
                        disabled={devCard === DevCard.VICTORY_POINT}
                        onClick={(event) => selectDevCardForUse(event, devCard)}
                        aria-label={labelDevCard(devCard)}
                        title={labelDevCard(devCard)}
                    >
                        <img
                          className="dev-card-image"
                          src={devCardToImage.get(devCard)}
                          alt=""
                        />
                        <span className="dev-card-count">{count}</span>
                    </button>

                    {devCard !== DevCard.VICTORY_POINT && selectedDevCard === devCard && createPortal(
                        <div
                          className="dev-card-confirm"
                          style={devCardConfirmPosition ? ({
                            left: devCardConfirmPosition.left,
                            top: devCardConfirmPosition.top,
                          } satisfies CSSProperties) : undefined}
                          role="group"
                          aria-label={`Use ${devCard}`}
                        >
                          <p className="dev-card-confirm-description">
                            {devCardDescriptions.get(devCard)}
                          </p>
                          <button className="dev-card-confirm-button dev-card-confirm-button--reject" type="button" onClick={rejectDevCardUse} aria-label="Reject">
                            X
                          </button>
                          <button className="dev-card-confirm-button dev-card-confirm-button--accept" type="button" onClick={acceptDevCardUse} aria-label="Accept">
                            v
                          </button>
                        </div>,
                        document.body
                    )}
                  </div>
                ))}
              </div>
            )}

            {client && (
              <div className="dev-card-item dev-card-price-anchor">
                <button
                  className="dev-card-slot dev-card-slot--image"
                  type="button"
                  onClick={buyDevCard}
                  aria-label="Buy development card"
                  title="Buy development card"
                >
                  <img
                    className="dev-card-image"
                    src={devCardBackImage}
                    alt=""
                  />
                </button>
                <PricePopover price={DEV_CARD_PRICE} />
              </div>
            )}
          </>
        )}
      </div>
    </>
  );

}
