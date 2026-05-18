import Board from "./Board.tsx";
import ControlPanel from "./control_pannel/controll_panel.tsx";

export default function Game() {
  return (
      <div style={{
        width: '100vw',
        height: '100vh',
        position: 'relative',
        overflow: 'hidden',
      }}>
        <Board />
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
