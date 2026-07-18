import Board from "./board/Board.tsx";
import ControlPanel from "./control_pannel/controll_panel.tsx";
import {useStompClient} from "./hooks.ts";
import ResourcePanel from "./resource-panel/ResourcePanel.tsx";
import DevPanel from "./dev-panel/DevPanel.tsx";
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
          <div className="game-layout__left-panels" id="left-panels-anchor">
            <BuildingBankPanel client={client} />
            <ResourcePanel client={client} />
            <DevPanel client={client} />
          </div>
        </aside>

        <main className="game-layout__board" aria-label="Catan board">
          <Board client={client} />
        </main>

        <aside className="game-layout__right" aria-label="Scoreboard and game log">
          <BankPanel client={client} />
          <ScoreboardPanel client={client} />
          <LoggerPanel client={client} />
        </aside>

        <div className="game-layout__floating-controls" aria-label="Turn controls">
          <ControlPanel />
        </div>
      </div>
  );
}
