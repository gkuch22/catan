import './App.css'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import Board from './board/Board.tsx'
import Lobby from './lobby/Lobby.tsx'
import ControlPanel from './control_pannel/controll_panel'
import Game from "./Game.tsx";

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Navigate to="/Lobby" replace />} />
        <Route path="/Lobby" element={<Lobby />} />
        <Route path="/game" element={<Game />} />
        <Route path="/board" element={<Board />} />
        <Route path="/game/control" element={<ControlPanel />} />
        <Route path="*" element={<Navigate to="/Lobby" replace />} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
