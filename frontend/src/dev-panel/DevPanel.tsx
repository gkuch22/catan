import type {Client} from "@stomp/stompjs";
import {useEffect, useState} from "react";
import "./DevPanel.css";
import {useDevCards} from "../hooks.ts";
import type {DevCard as DevCardType, TurnPhase} from "../GeneralTypes.ts";
import {UseDevCardRequest} from "./messages/requests/UseDevCardRequest.ts";
import {
  GAME_MONOPOLY_RESOURCE,
  GAME_KNIGHT_TAKE_RESOURCE,
  GAME_USE_DEV_CARD,
  GAME_YEAR_OF_PLENTY_RESOURCES,
  KNIGHT_TAKE_RESOURCE_TOPIC_SUFFIX,
  MONOPOLY_DEV_CARD_TOPIC_URL,
  YEAR_OF_PLENTY_DEV_CARD_TOPIC_SUFFIX,
} from "../control_pannel/GameConfig.ts";
import type {Resource} from "../board/types.ts";
import {resourceToResourceCardImage} from "../resource-panel/mappings.ts";
import {MonopolyResourceRequest} from "./messages/requests/MonopolyResourceRequest.ts";
import {YearOfPlentyResourceRequest} from "./messages/requests/YearOfPlentyResourceRequest.ts";
import {KnightTakeResourceRequest} from "./messages/requests/KnightTakeResourceRequest.ts";

const MONOPOLY_RESOURCES: Resource[] = ["WOOD", "STONE", "WHEAT", "BRICK", "SHEEP"];

interface DevPanelProps {
  client: Client | null;
}

export default function DevPanel({ client }: DevPanelProps) {
  const devCards = useDevCards(client);
  const [selectedDevCard, setSelectedDevCard] = useState<DevCardType | null>(null);
  const [monopolyPromptOpen, setMonopolyPromptOpen] = useState(false);
  const [yearOfPlentyPromptOpen, setYearOfPlentyPromptOpen] = useState(false);
  const [yearOfPlentyResources, setYearOfPlentyResources] = useState<Resource[]>([]);
  const [knightTargetPlayerIds, setKnightTargetPlayerIds] = useState<string[]>([]);

  const filteredDevCards: [DevCardType, number][] = [];

  for (const [devCard, count] of Object.entries(devCards)) {
    if (count > 0) filteredDevCards.push([devCard as DevCardType, count]);
  }

  useEffect(() => {
    if (!client) return;

    const subscription = client.subscribe(MONOPOLY_DEV_CARD_TOPIC_URL, (msg) => {
      const event = JSON.parse(msg.body) as { currentPlayerId?: string; currentTurnId?: number; turnPhase?: TurnPhase };
      console.log(event);
      const playerId = localStorage.getItem("playerId") ?? "";

      if (event.currentPlayerId !== playerId) {
        return;
      }

      if (event.currentTurnId != null) {
        localStorage.setItem("turnId", event.currentTurnId.toString());
      }

      if (event.turnPhase != null) {
        localStorage.setItem("turnPhase", event.turnPhase);
      }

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

      if (event.currentTurnId != null) {
        localStorage.setItem("turnId", event.currentTurnId.toString());
      }

      if (event.turnPhase != null) {
        localStorage.setItem("turnPhase", event.turnPhase);
      }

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

      if (event.currentTurnId != null) {
        localStorage.setItem("turnId", event.currentTurnId.toString());
      }

      if (event.turnPhase != null) {
        localStorage.setItem("turnPhase", event.turnPhase);
      }

      setYearOfPlentyResources([]);
      setYearOfPlentyPromptOpen(true);
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  const rejectDevCardUse = () => {
    setSelectedDevCard(null);
  };

  const acceptDevCardUse = () => {
    if (!client || !selectedDevCard) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const turnId = Number(localStorage.getItem("turnId") ?? "0");
    const turnPhase = localStorage.getItem("turnPhase") as TurnPhase;

    client.publish({
      destination: GAME_USE_DEV_CARD,
      body: JSON.stringify(new UseDevCardRequest(playerId, turnId, turnPhase, selectedDevCard)),
    });

    setSelectedDevCard(null);
  };

  const selectMonopolyResource = (resource: Resource) => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const turnId = Number(localStorage.getItem("turnId") ?? "0");
    const turnPhase = localStorage.getItem("turnPhase") as TurnPhase;

    client.publish({
      destination: GAME_MONOPOLY_RESOURCE,
      body: JSON.stringify(new MonopolyResourceRequest(playerId, turnId, turnPhase, resource)),
    });

    setMonopolyPromptOpen(false);
  };

  const selectYearOfPlentyResource = (resource: Resource) => {
    const selectedCount = yearOfPlentyResources.filter((selectedResource) => selectedResource === resource).length;

    if (selectedCount >= 2) {
      const resourceIndex = yearOfPlentyResources.findIndex((selectedResource) => selectedResource === resource);
      setYearOfPlentyResources(yearOfPlentyResources.filter((_, index) => index !== resourceIndex));
      return;
    }

    if (selectedCount === 1 && yearOfPlentyResources.length < 2) {
      setYearOfPlentyResources([...yearOfPlentyResources, resource]);
      return;
    }

    if (selectedCount === 1) {
      const resourceIndex = yearOfPlentyResources.findIndex((selectedResource) => selectedResource === resource);
      setYearOfPlentyResources(yearOfPlentyResources.filter((_, index) => index !== resourceIndex));
      return;
    }

    if (yearOfPlentyResources.length < 2) {
      setYearOfPlentyResources([...yearOfPlentyResources, resource]);
    }
  };

  const submitYearOfPlentyResources = () => {
    if (!client || yearOfPlentyResources.length !== 2) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const turnId = Number(localStorage.getItem("turnId") ?? "0");
    const turnPhase = localStorage.getItem("turnPhase") as TurnPhase;

    client.publish({
      destination: GAME_YEAR_OF_PLENTY_RESOURCES,
      body: JSON.stringify(new YearOfPlentyResourceRequest(playerId, turnId, turnPhase, yearOfPlentyResources)),
    });

    setYearOfPlentyPromptOpen(false);
    setYearOfPlentyResources([]);
  };

  const selectKnightTarget = (targetPlayerId: string) => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    const turnId = Number(localStorage.getItem("turnId") ?? "0");
    const turnPhase = localStorage.getItem("turnPhase") as TurnPhase;

    client.publish({
      destination: GAME_KNIGHT_TAKE_RESOURCE,
      body: JSON.stringify(new KnightTakeResourceRequest(playerId, turnId, turnPhase, targetPlayerId)),
    });

    setKnightTargetPlayerIds([]);
  };

  if (filteredDevCards.length === 0 && !monopolyPromptOpen && !yearOfPlentyPromptOpen && knightTargetPlayerIds.length === 0) return null;

  return (
    <>
      <div className="dev-panel-shell">
        {monopolyPromptOpen && (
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
          </div>
        )}

        {yearOfPlentyPromptOpen && (
          <div className="year-of-plenty-picker" role="dialog" aria-label="Choose Year of Plenty resources">
            <div className="year-of-plenty-resource-grid">
              {MONOPOLY_RESOURCES.map((resource) => {
                const selectedCount = yearOfPlentyResources.filter((selectedResource) => selectedResource === resource).length;

                return (
                  <button
                    key={resource}
                    className="monopoly-resource-button"
                    type="button"
                    onClick={() => selectYearOfPlentyResource(resource)}
                    aria-label={resource}
                    title={resource}
                  >
                    <img
                      className="monopoly-resource-image"
                      src={resourceToResourceCardImage.get(resource)}
                      alt=""
                    />
                    {selectedCount > 0 && (
                      <span className="year-of-plenty-resource-count">
                        {selectedCount}
                      </span>
                    )}
                  </button>
                );
              })}
            </div>
            <button
              className="year-of-plenty-submit"
              type="button"
              onClick={submitYearOfPlentyResources}
              disabled={yearOfPlentyResources.length !== 2}
            >
              Submit
            </button>
          </div>
        )}

        {knightTargetPlayerIds.length > 0 && (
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
          </div>
        )}

        {filteredDevCards.length > 0 && (
          <div className="dev-panel">
            {filteredDevCards.map(([devCard, count]) => (
              <div key={devCard} className="dev-card-item">
                <button
                    className="dev-card-slot"
                    type="button"
                    onClick={() => setSelectedDevCard(devCard)}
                >
                    <span className="dev-card-name">{devCard}</span>
                    <span className="dev-card-count">{count}</span>
                </button>

                {selectedDevCard === devCard && (
                    <div className="dev-card-confirm" role="group" aria-label={`Use ${devCard}`}>
                      <button className="dev-card-confirm-button dev-card-confirm-button--reject" type="button" onClick={rejectDevCardUse} aria-label="Reject">
                        X
                      </button>
                      <button className="dev-card-confirm-button dev-card-confirm-button--accept" type="button" onClick={acceptDevCardUse} aria-label="Accept">
                        v
                      </button>
                    </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </>
  );

}
