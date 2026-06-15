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

  return (
      <div className="game-layout">
        <aside className="game-layout__left" aria-label="Player panels">
          <BuildingBankPanel client={client} />
          <ResourcePanel client={client} />
          <DevPanel client={client} />
          <ExchangePanel client={client} />
        </aside>

        <main className="game-layout__board" aria-label="Catan board">
          <Board client={client} />
        </main>

        <aside className="game-layout__right" aria-label="Scoreboard and game log">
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
      </div>
  );
}
