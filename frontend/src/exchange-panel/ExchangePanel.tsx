import type {Client} from "@stomp/stompjs";
import {useState} from 'react';
import {resourceToResourceCardImage} from '../board/mappings.ts';
import buttonExchange from '../assets/exchange/button-exchange.png';
import portExchange from '../assets/exchange/port-exchange.png';
import bankExchange from '../assets/exchange/bank-exchange.png';
import playerExchange from '../assets/exchange/player-exchange.png';
import {
  requestExchangeBank,
  requestExchangePlayer,
  requestExchangePort,
  useResources,
  useScoreboard
} from "../hooks.ts";
import {EXCHANGE_RESOURCES, type ExchangeResource, type Resource} from "../board/types.ts";
import RequestingExchangePanel from './RequestingExchangePanel.tsx';
import RequestedExchangePanel from './RequestedExchangePanel.tsx';
import './ExchangePanel.css';

const EMPTY: Record<ExchangeResource, number> = { WOOD: 0, STONE: 0, WHEAT: 0, BRICK: 0, SHEEP: 0 };


interface SlotProps {
  resource: ExchangeResource;
  count?: number;
  hide?: boolean;
  onClick?: () => void;
}

export function Slot({ resource, count, hide, onClick }: SlotProps) {
  return (
      <div
          onClick={onClick}
          className={`exchange-slot ${hide ? 'exchange-slot--hide' : ''} ${onClick ? 'exchange-slot--clickable' : ''}`}
      >
        {!hide && (
            <img
                src={resourceToResourceCardImage.get(resource as Resource)}
                alt={resource}
                className="exchange-slot__img"
            />
        )}
        {count !== undefined && count > 0 && (
            <span className="exchange-slot__count">{count}</span>
        )}
      </div>
  );
}


interface ExchangePanelProps {
  client: Client | null;
}

export default function ExchangePanel({ client }: ExchangePanelProps) {
  const playerResources = useResources(client);
  const [open, setOpen] = useState(false);
  const [offering, setOffering] = useState<Record<ExchangeResource, number>>(EMPTY);
  const [requesting, setRequesting] = useState<Record<ExchangeResource, number>>(EMPTY);

  const players = useScoreboard(client);
  const localPlayerId = localStorage.getItem("playerId") ?? "";
  const isMyTurn = players.some(p => p.id === localPlayerId && p.currentTurn);

  function handleOpen() {
    setOffering({ ...EMPTY });
    setRequesting({ ...EMPTY });
    setOpen(true);
  }

  function handleClose() {
    setOpen(false);
  }

  function addOffering(r: ExchangeResource) {
    if (playerResources[r] - offering[r] <= 0) return;
    setOffering(prev => ({ ...prev, [r]: prev[r] + 1 }));
  }
  function removeOffering(r: ExchangeResource) {
    if (offering[r] <= 0) return;
    setOffering(prev => ({ ...prev, [r]: prev[r] - 1 }));
  }
  function addRequesting(r: ExchangeResource) {
    setRequesting(prev => ({ ...prev, [r]: prev[r] + 1 }));
  }
  function removeRequesting(r: ExchangeResource) {
    if (requesting[r] <= 0) return;
    setRequesting(prev => ({ ...prev, [r]: prev[r] - 1 }));
  }

  return (
      <div className="exchange-panel-root">
        <img
            src={buttonExchange}
            alt="exchange"
            title="Exchange resources"
            onClick={isMyTurn ? handleOpen : undefined}
            className="exchange-toggle"
        />

        {open && (
            <>
              <div className="exchange-backdrop" onClick={handleClose} />
              <div className="exchange-panel" onClick={e => e.stopPropagation()}>

                <div className="exchange-header">
                  <button className="exchange-close" onClick={handleClose}>x</button>
                </div>

                <div className="exchange-label">your resources</div>
                <div className="exchange-row">
                  {EXCHANGE_RESOURCES.map(r => {
                    const count = playerResources[r] - offering[r];
                    return <Slot key={r} resource={r} count={count} hide={count <= 0} onClick={count > 0 ? () => addOffering(r) : undefined} />;
                  })}
                </div>

                <div className="exchange-label">offering</div>
                <div className="exchange-row">
                  {EXCHANGE_RESOURCES.map(r => {
                    const count = offering[r];
                    return <Slot key={r} resource={r} count={count} hide={count <= 0} onClick={count > 0 ? () => removeOffering(r) : undefined} />;
                  })}
                </div>

                <hr className="exchange-divider" />

                <div className="exchange-label">requesting</div>
                <div className="exchange-row">
                  {EXCHANGE_RESOURCES.map(r => {
                    const count = requesting[r];
                    return <Slot key={r} resource={r} count={count} hide={count <= 0} onClick={count > 0 ? () => removeRequesting(r) : undefined} />;
                  })}
                </div>

                <div className="exchange-label">pick resources</div>
                <div className="exchange-row">
                  {EXCHANGE_RESOURCES.map(r => (
                      <Slot key={r} resource={r} onClick={() => addRequesting(r)} />
                  ))}
                </div>

                <div className="exchange-actions">
                  {[
                    { img: bankExchange, label: 'Bank', fn: () => { requestExchangeBank(client, offering, requesting); handleClose(); } },
                    { img: portExchange, label: 'Port', fn: () => { requestExchangePort(client, offering, requesting); handleClose(); } },
                    { img: playerExchange, label: 'Player', fn: () => { requestExchangePlayer(client, offering, requesting); handleClose(); } },
                  ].map(btn => (
                      <img
                          key={btn.label}
                          src={btn.img}
                          alt={btn.label}
                          onClick={btn.fn}
                          className="exchange-action-btn" />
                  ))}
                </div>

              </div>
            </>
        )}

        <div className="exchange-offers" aria-label="Trade offers">
          <RequestingExchangePanel client={client} />
          <RequestedExchangePanel client={client} />
        </div>
      </div>
  );
}
