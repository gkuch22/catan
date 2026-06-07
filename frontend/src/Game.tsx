import {useState} from "react";
import Board from "./board/Board.tsx";
import ControlPanel from "./control_pannel/controll_panel.tsx";
import {useStompClient} from "./hooks.ts";
import ResourcePanel from "./resource-panel/ResourcePanel.tsx";
import DevPanel from "./dev-panel/DevPanel.tsx";
import ExchangePanel from "./exchange-panel/ExchangePanel.tsx";
import RequestingExchangePanel from "./exchange-panel/RequestingExchangePanel.tsx";
import RequestedExchangePanel from "./exchange-panel/RequestedExchangePanel.tsx";
import ScoreboardPanel from "./scoreboard-panel/ScoreboardPanel.tsx";
import LoggerPanel from "./logger-panel/LoggerPanel.tsx";
import BankPanel from "./bank-panel/BankPanel.tsx";
import BuildingBankPanel from "./building_bank_panel/buildingbank.tsx";
import "./Game.css";

export default function Game() {
  const client = useStompClient();
  const [rightPanelOpen, setRightPanelOpen] = useState(false);
  const [resourcesOpen, setResourcesOpen] = useState(false);

  return (
      <div className="game-layout">
        <main className="game-layout__board" aria-label="Catan board">
          <Board client={client} />
        </main>

        <button
          type="button"
          className="game-layout__right-panel-toggle"
          aria-label={rightPanelOpen ? "Hide game panel" : "Show game panel"}
          aria-expanded={rightPanelOpen}
          onClick={() => setRightPanelOpen((open) => !open)}
        >
          <span className="game-layout__right-panel-toggle-line" />
          <span className="game-layout__right-panel-toggle-line" />
          <span className="game-layout__right-panel-toggle-line" />
        </button>

        <aside
          className={`game-layout__right-panel${rightPanelOpen ? " game-layout__right-panel--open" : ""}`}
          aria-label="Scoreboard and game log"
        >
          <ScoreboardPanel client={client} />
          <LoggerPanel client={client} />
          <BankPanel client={client} />
        </aside>

        <div className="game-layout__trade-offers" aria-label="Trade offers">
          <RequestingExchangePanel client={client}/>
          <RequestedExchangePanel client={client}/>
        </div>

        <div className="game-layout__floating-controls" aria-label="Turn controls">
          <ControlPanel />
        </div>

        <button
          type="button"
          className="game-layout__resources-toggle"
          aria-label={resourcesOpen ? "Hide player cards" : "Show player cards"}
          aria-expanded={resourcesOpen}
          onClick={() => setResourcesOpen((open) => !open)}
        >
          Cards
        </button>

        <footer className={`game-layout__bottom-panel${resourcesOpen ? " game-layout__bottom-panel--open" : ""}`}>
          <section className="game-layout__owned-panel" aria-label="Owned resources and development cards">
            <BuildingBankPanel client={client} />
            <ResourcePanel client={client} />
            <DevPanel client={client} />
            <ExchangePanel client={client} />
          </section>
        </footer>
      </div>
  );
}
