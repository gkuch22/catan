import type {Client} from "@stomp/stompjs";
import {requestExchangePlayerAccept, useIncomingOffers} from "../hooks.ts";
import {colorStringToColorHex, resourceToResourceCardImage} from "../board/mappings.ts";
import {type Color, EXCHANGE_RESOURCES, type Player, type Resource} from "../board/types.ts";
import './RequestedExchangePanel.css';

interface RequestedExchangePanelProps {
  client: Client | null;
  players: Record<string, Player>;
}

export default function RequestedExchangePanel({ client, players }: RequestedExchangePanelProps) {
  const offers = useIncomingOffers(client);

  if (offers.length === 0) return null;

  return (
      <div className="reqd-panel">
        <div className="reqd-panel__scroll">

          {offers.map(offer => (
            <div key={offer.offerId} className="reqd-offer">

              <div className="reqd-offer__header">
                <div
                    className="reqd-offer__from"
                    style={{ background: colorStringToColorHex.get(players[offer.fromPlayerId]?.color as Color) }}
                />
                <span className="reqd-offer__label">trade offer</span>
              </div>

              <div className="reqd-offer__row-label">they offer</div>
              <div className="reqd-offer__row">
                {EXCHANGE_RESOURCES.map(r => {
                  const count = offer.offering[r] ?? 0;
                  if (count <= 0) return null;
                  return (
                      <div key={r} className="reqd-offer__slot">
                        <img src={resourceToResourceCardImage.get(r as Resource)} alt={r} className="reqd-offer__img" />
                        <span className="reqd-offer__count">{count}</span>
                      </div>
                  );
                })}
              </div>

              <div className="reqd-offer__row-label">they want</div>
              <div className="reqd-offer__row">
                {EXCHANGE_RESOURCES.map(r => {
                  const count = offer.requesting[r] ?? 0;
                  if (count <= 0) return null;
                  return (
                      <div key={r} className="reqd-offer__slot">
                        <img src={resourceToResourceCardImage.get(r as Resource)} alt={r} className="reqd-offer__img" />
                        <span className="reqd-offer__count">{count}</span>
                      </div>
                  );
                })}
              </div>

              <div className="reqd-offer__actions">
                <button
                    className="reqd-offer__btn reqd-offer__btn--accept"
                    onClick={() => requestExchangePlayerAccept(client, offer.offerId)}
                >✓</button>
                <button
                    className="reqd-offer__btn reqd-offer__btn--decline"
                    // onClick={() => )} TODO
                >✕</button>
              </div>

            </div>
        ))}
        </div>
      </div>
  );
}

