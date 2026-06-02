import Board from "./board/Board.tsx";
import ControlPanel from "./control_pannel/controll_panel.tsx";
import {useStompClient} from "./hooks.ts";
import ResourcePanel from "./resource-panel/ResourcePanel.tsx";
import DevPanel from "./dev-panel/DevPanel.tsx";
import ExchangePanel from "./exchange-panel/ExchangePanel.tsx";

export default function Game() {
  const client = useStompClient();

  return (
      <div style={{
        width: '100vw',
        height: '100vh',
        position: 'relative',
        overflow: 'hidden',
      }}>
        <Board client={client} />

        <div style={{
          position: 'absolute',
          top: 16,
          left: 16,
        }}>
          <ResourcePanel client={client} />
        </div>

        <div style={{
          position: 'absolute',
          top: 16,
          right: 16,
        }}>
          <DevPanel client={client} />
        </div>

        <div style={{ position: 'absolute', bottom: 90, right: 16 }}>
          <ExchangePanel client={client} />
        </div>

        <div style={{
          position: 'absolute',
          bottom: 0,
          left: 0,
          right: 0,
        }}>
          <ControlPanel />
        </div>
      </div>
  );
}
