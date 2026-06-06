import './App.css'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import Board from './board/Board.tsx'
import Lobby from './lobby/Lobby.tsx'
import DevPanel from './dev-panel/DevPanel.tsx'
import ControlPanel from './control_pannel/controll_panel'
import Game from "./Game.tsx"
import { useStompClient } from './hooks.ts'
import FinishPage from './game_finished/finish_page.tsx'

function BoardRoute() {
  const client = useStompClient()

  return <Board client={client} />
}

function App() {
  const client = useStompClient();


  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Navigate to="/Lobby" replace />} />
        <Route path="/Lobby" element={<Lobby />} />
        <Route path="/game" element={<Game />} />
        <Route path="/board" element={<BoardRoute />} />
        <Route path="/game/control" element={<ControlPanel />} />
        <Route path="/game/devcards" element={<DevPanel client={client} />} />
        <Route path="/finish" element={ <FinishPage /> } />
        <Route path="*" element={<Navigate to="/Lobby" replace />} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
