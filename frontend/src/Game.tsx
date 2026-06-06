import Board from "./board/Board.tsx";
import ControlPanel from "./control_pannel/controll_panel.tsx";
import {usePlayers, useStompClient} from "./hooks.ts";
import ResourcePanel from "./resource-panel/ResourcePanel.tsx";
import DevPanel from "./dev-panel/DevPanel.tsx";
import ExchangePanel from "./exchange-panel/ExchangePanel.tsx";
import RequestingExchangePanel from "./exchange-panel/RequestingExchangePanel.tsx";
import RequestedExchangePanel from "./exchange-panel/RequestedExchangePanel.tsx";
import ScoreboardPanel from "./scoreboard-panel/ScoreboardPanel.tsx";
import LoggerPanel from "./logger-panel/LoggerPanel.tsx";
import "./Game.css";

export default function Game() {
  const client = useStompClient();
  const players = usePlayers(client);

  return (
      <div className="game-layout">
        <aside className="game-layout__left" aria-label="Player panels">
          <ResourcePanel client={client} />
          <ScoreboardPanel client={client} />
        </aside>

        <main className="game-layout__board" aria-label="Catan board">
          <Board client={client} players={players} />
        </main>

        <aside className="game-layout__right" aria-label="Game action panels">
          <DevPanel client={client} />
          <LoggerPanel client={client} />
        </aside>

        <div style={{ position: 'absolute', bottom: 90, right: 16 }}>
          <ExchangePanel client={client} />
        </div>

        <div style={{ position: 'absolute', bottom: 90, left: 16 }}>
          <RequestingExchangePanel client={client} players={players}/>
        </div>

        <div style={{ position: 'absolute', bottom: 90, left: 16 }}>
          <RequestedExchangePanel client={client} players={players}/>
        </div>

        <footer className="game-layout__controls">
          <ControlPanel />
        </footer>
      </div>
  );
}
