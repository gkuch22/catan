import type {Client} from "@stomp/stompjs";
import {
  colorToBigHouseImage,
  colorStringToColorHex,
  colorToSmallHouseImage,
  resourceToResourceCardImage,
} from "../board/mappings.ts";
import {useBuildingBank} from "../hooks.ts";
import type {Resource} from "../board/types.ts";
import type {TurnPhase} from "../GeneralTypes.ts";
import {getTurnRequestMetadata} from "../turnSnapshot.ts";
import {BuyDevCardRequest} from "../dev-panel/messages/requests/BuyDevCardRequest.ts";
import {GAME_BUY_DEV_CARD} from "../control_pannel/GameConfig.ts";
import devCardBackImage from "../assets/dev/card_back.svg";
import ExchangePanel from "../exchange-panel/ExchangePanel.tsx";
import "./buildingbank.css";

interface BuildingBankPanelProps {
  client: Client | null;
}

type PriceItem = {
  resource: Exclude<Resource, "DESERT">;
  count: number;
};

const DEV_CARD_PRICE: PriceItem[] = [
  { resource: "WHEAT", count: 1 },
  { resource: "STONE", count: 1 },
  { resource: "SHEEP", count: 1 },
];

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

export default function BuildingBankPanel({ client }: BuildingBankPanelProps) {
  const buildingBank = useBuildingBank(client);
  const color = buildingBank.color ?? "RED";
  const roadColorHex = colorStringToColorHex.get(color) ?? "#fd6758";

  const pieces = [
    {
      key: "roads",
      label: "Roads",
      count: buildingBank.roads,
      image: undefined,
    },
    {
      key: "houses",
      label: "Settlements",
      count: buildingBank.houses,
      image: colorToSmallHouseImage.get(color),
    },
    {
      key: "upgrades",
      label: "Cities",
      count: buildingBank.upgrades,
      image: colorToBigHouseImage.get(color),
    },
  ];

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

  return (
    <div className="building-bank-panel" aria-label="Building pieces left">
      {pieces.map((piece) => (
        <div
          key={piece.key}
          className={`building-bank-panel__slot building-bank-panel__slot--${piece.key}`}
          title={`${piece.label} left`}
        >
          {piece.key === "roads" ? (
            <svg
              className="building-bank-panel__road"
              viewBox="0 0 40 40"
              role="img"
              aria-label={piece.label}
            >
              <rect
                x="5"
                y="16"
                width="30"
                height="7"
                rx="4"
                fill={roadColorHex}
                stroke="#2b2a2d"
                strokeWidth="1.4"
                transform="rotate(90 20 20)"
              />
            </svg>
          ) : (
            <img
              src={piece.image}
              alt={piece.label}
              className="building-bank-panel__image"
            />
          )}
          <span className="building-bank-panel__count">{piece.count}</span>
        </div>
      ))}

      {client && (
        <div className="building-bank-panel__slot building-bank-panel__slot--buy dev-card-price-anchor">
          <button
            className="building-bank-panel__buy-button"
            type="button"
            onClick={buyDevCard}
            aria-label="Buy development card"
            title="Buy development card"
          >
            <img
              className="building-bank-panel__buy-image"
              src={devCardBackImage}
              alt=""
            />
          </button>
          <PricePopover price={DEV_CARD_PRICE} />
        </div>
      )}

      <ExchangePanel client={client} />
    </div>
  );
}
