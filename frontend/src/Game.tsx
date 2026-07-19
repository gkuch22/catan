import {useState} from "react";
import Board from "./board/Board.tsx";
import ControlPanel from "./control_pannel/controll_panel.tsx";
import {useStompClient} from "./hooks.ts";
import ResourcePanel from "./resource-panel/ResourcePanel.tsx";
import DevPanel from "./dev-panel/DevPanel.tsx";
import ScoreboardPanel from "./scoreboard-panel/ScoreboardPanel.tsx";
import LoggerPanel from "./logger-panel/LoggerPanel.tsx";
import BankPanel from "./bank-panel/BankPanel.tsx";
import BuildingBankPanel from "./building_bank_panel/buildingbank.tsx";
import {BankIcon, LogsIcon, ScoreboardIcon} from "./mobile-panel-icons.tsx";
import "./Game.css";

type MobilePanel = "bank" | "scoreboard" | "logs" | null;

export default function Game() {
  const client = useStompClient();
  const [mobilePanel, setMobilePanel] = useState<MobilePanel>(null);

  const toggleMobilePanel = (panel: MobilePanel) => {
    setMobilePanel((current) => (current === panel ? null : panel));
  };

  const itemClass = (panel: MobilePanel) =>
    `game-layout__right-item${mobilePanel === panel ? " game-layout__right-item--active" : ""}`;

  const tabClass = (panel: MobilePanel) =>
    `game-layout__tab-button${mobilePanel === panel ? " game-layout__tab-button--active" : ""}`;

  return (
      <div className="game-layout">
        <aside className="game-layout__left" aria-label="Player panels">
          <div className="game-layout__left-panels" id="left-panels-anchor">
            <BuildingBankPanel client={client} />
            <div className="game-layout__left-split">
              <ResourcePanel client={client} />
              <DevPanel client={client} />
            </div>
          </div>
        </aside>

        <main className="game-layout__board" aria-label="Catan board">
          <Board client={client} />
        </main>

        {mobilePanel && (
          <div className="game-layout__mobile-backdrop" onClick={() => setMobilePanel(null)} />
        )}

        <aside className="game-layout__right" aria-label="Scoreboard and game log">
          <div className={itemClass("bank")}>
            <BankPanel client={client} />
          </div>
          <div className={itemClass("scoreboard")}>
            <ScoreboardPanel client={client} />
          </div>
          <div className={itemClass("logs")}>
            <LoggerPanel client={client} />
          </div>
        </aside>

        <div className="game-layout__floating-controls" aria-label="Turn controls">
          <div className="game-layout__mobile-tabs" aria-label="Panels">
            <button
              type="button"
              className={tabClass("bank")}
              onClick={() => toggleMobilePanel("bank")}
              aria-label="Bank"
              aria-pressed={mobilePanel === "bank"}
            >
              <BankIcon />
            </button>
            <button
              type="button"
              className={tabClass("scoreboard")}
              onClick={() => toggleMobilePanel("scoreboard")}
              aria-label="Scoreboard"
              aria-pressed={mobilePanel === "scoreboard"}
            >
              <ScoreboardIcon />
            </button>
            <button
              type="button"
              className={tabClass("logs")}
              onClick={() => toggleMobilePanel("logs")}
              aria-label="Logs"
              aria-pressed={mobilePanel === "logs"}
            >
              <LogsIcon />
            </button>
          </div>
          <ControlPanel />
        </div>
      </div>
  );
}
