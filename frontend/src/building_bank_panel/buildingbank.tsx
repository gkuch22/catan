import type {Client} from "@stomp/stompjs";
import {
  colorToBigHouseImage,
  colorToRoadImage,
  colorToSmallHouseImage,
} from "../board/mappings.ts";
import {useBuildingBank} from "../hooks.ts";
import "./buildingbank.css";

interface BuildingBankPanelProps {
  client: Client | null;
}

export default function BuildingBankPanel({ client }: BuildingBankPanelProps) {
  const buildingBank = useBuildingBank(client);
  const color = buildingBank.color ?? "RED";

  const pieces = [
    {
      key: "roads",
      label: "Roads",
      count: buildingBank.roads,
      image: colorToRoadImage.get(color),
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

  return (
    <div className="building-bank-panel" aria-label="Building pieces left">
      {pieces.map((piece) => (
        <div
          key={piece.key}
          className={`building-bank-panel__slot building-bank-panel__slot--${piece.key}`}
          title={`${piece.label} left`}
        >
          <img
            src={piece.image}
            alt={piece.label}
            className="building-bank-panel__image"
          />
          <span className="building-bank-panel__count">{piece.count}</span>
        </div>
      ))}
    </div>
  );
}
