import type {Client} from "@stomp/stompjs";
import type {Resource} from "../board/types.ts";
import {resourceToResourceCardImage} from "../board/mappings.ts";
import {useBank} from "../hooks.ts";
import "./BankPanel.css";
import devCardBackImage from "../assets/dev/card_back.svg";

interface BankPanelProps {
  client: Client | null;
}

const BANK_RESOURCES: Exclude<Resource, "DESERT">[] = ["WOOD", "STONE", "WHEAT", "BRICK", "SHEEP"];

function labelResource(resource: Resource) {
  return resource.charAt(0) + resource.slice(1).toLowerCase();
}

export default function BankPanel({ client }: BankPanelProps) {
  const bank = useBank(client);

  return (
    <div className="bank-panel" aria-label="Bank cards left">
      {BANK_RESOURCES.map((resource) => (
        <div key={resource} className="bank-panel__slot" title={`${labelResource(resource)} in bank`}>
          <img
            src={resourceToResourceCardImage.get(resource)}
            alt={labelResource(resource)}
            className="bank-panel__resource-image"
          />
          <span className="bank-panel__count">{bank.resources[resource] ?? 0}</span>
        </div>
      ))}

      <div className="bank-panel__slot bank-panel__slot--dev" title="Development cards in bank">
        <img
          src={devCardBackImage}
          alt="Development cards"
          className="bank-panel__dev-card-image"
        />
        <span className="bank-panel__count">{bank.devCardsLeft ?? 0}</span>
      </div>
    </div>
  );
}
