import type {Client} from "@stomp/stompjs";
import {
  getLocalPlayerForCurrentTurn,
  requestExchangePlayerCancel, requestExchangePlayerConfirm, useOutgoingOffers
} from "../hooks.ts";
import {colorStringToColorHex, resourceToResourceCardImage} from "../board/mappings.ts";
import {EXCHANGE_RESOURCES, type Player, type Resource} from "../board/types.ts";
import './RequestingExchangePanel.css';

interface RequestingExchangePanelProps {
  client: Client | null;
  players: Record<string, Player>;
}

export default function RequestingExchangePanel({ client, players }: RequestingExchangePanelProps) {
  const { offers, accepted } = useOutgoingOffers(client);

  const myId = getLocalPlayerForCurrentTurn();

  if (offers.length === 0) return null;
  if (!myId) return null;

  const otherPlayers = Object.values(players).filter(p => p.id !== myId);

  return (
      <div className="req-panel">
        <div className="req-panel__scroll">

          {offers.map(offer => {
            const acceptors = accepted[offer.offerId] ?? [];
            const acceptorIds = new Set(acceptors.map(a => a.fromPlayerId));

            return (
                <div key={offer.offerId} className="req-offer">

                  <div className="req-offer__header">
                    <span className="req-offer__label">your offer</span>
                    <button
                        className="req-offer__cancel"
                        onClick={() => requestExchangePlayerCancel(client, offer.offerId)}
                    >
                      x
                    </button>
                  </div>

                  <div className="req-offer__row-label">
                    offering
                  </div>
                  <div className="req-offer__row">
                    {EXCHANGE_RESOURCES.map(r => {
                      const count = offer.offering[r]
                      if (count <= 0) return null;
                      return (
                          <div key={r} className="req-offer__slot">
                            <img src={resourceToResourceCardImage.get(r as Resource)} alt={r} className="req-offer__img" />
                            <span className="req-offer__count">{count}</span>
                          </div>
                      );
                    })}
                  </div>

                  <div className="req-offer__row-label">
                    requesting
                  </div>
                  <div className="req-offer__row">
                    {EXCHANGE_RESOURCES.map(r => {
                      const count = offer.requesting[r] ?? 0;
                      if (count <= 0) return null;
                      return (
                          <div key={r} className="req-offer__slot">
                            <img src={resourceToResourceCardImage.get(r as Resource)} alt={r} className="req-offer__img" />
                            <span className="req-offer__count">{count}</span>
                          </div>
                      );
                    })}
                  </div>

                  <div className="req-offer__acceptors">
                    {otherPlayers.map((player: Player) => {
                      const hasAccepted = acceptorIds.has(player.id as string);
                      const color = colorStringToColorHex.get(player.color);
                      return (
                          <button
                              key={player.id as string}
                              className={`req-offer__acceptor-btn ${hasAccepted ? 'req-offer__acceptor-btn--active' : 'req-offer__acceptor-btn--disabled'}`}
                              style={{ background: color }}
                              disabled={!hasAccepted}
                              onClick={() => requestExchangePlayerConfirm(client, offer.offerId, player.id as string)}
                          >
                            ✓
                          </button>
                      );
                    })}
                  </div>

                </div>
            );
        })}
        </div>
      </div>
  );
}

