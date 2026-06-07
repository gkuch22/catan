import type {Client} from "@stomp/stompjs";
import {requestExchangePlayerAccept, requestExchangePlayerDecline, useIncomingOffers, useScoreboard} from "../hooks.ts";
import {colorStringToColorHex, resourceToResourceCardImage} from "../board/mappings.ts";
import {type Color, EXCHANGE_RESOURCES, type Resource} from "../board/types.ts";
import './RequestedExchangePanel.css';
import {useState} from "react";

interface RequestedExchangePanelProps {
  client: Client | null;
}

export default function RequestedExchangePanel({ client }: RequestedExchangePanelProps) {
  const offers = useIncomingOffers(client);
  const players = useScoreboard(client);

  const [choices, setChoices] = useState<Record<string, 'accept' | 'decline' | null>>({});

  if (offers.length === 0) return null;

  return (
      <div className="reqd-panel">
        <div className="reqd-panel__scroll">

          {offers.map(offer => {
            const fromPlayer = players.find(p => p.id === offer.fromPlayerId);

            return (
                <div key={offer.offerId} className="reqd-offer">

                  <div className="reqd-offer__header">
                    <div
                        className="reqd-offer__from"
                        style={{ background: colorStringToColorHex.get(fromPlayer?.color as Color) }}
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
                        className={`reqd-offer__btn reqd-offer__btn--accept ${choices[offer.offerId] === 'accept' ? 'reqd-offer__btn--selected' : ''}`}
                        onClick={() => {
                            requestExchangePlayerAccept(client, offer.offerId);
                            setChoices(prev => ({ ...prev, [offer.offerId]: 'accept' }));
                        }}
                    >✓</button>
                    <button
                        className={`reqd-offer__btn reqd-offer__btn--decline ${choices[offer.offerId] === 'decline' ? 'reqd-offer__btn--selected' : ''}`}
                        onClick={() => {
                            requestExchangePlayerDecline(client, offer.offerId);
                            setChoices(prev => ({ ...prev, [offer.offerId]: 'decline' }));
                        }}
                    >✕</button>
                  </div>
                </div>
            )
          })}
        </div>
      </div>
  );
}

