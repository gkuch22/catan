import './App.css'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import Game from './Game.tsx'
import Lobby from './lobby/Lobby.tsx'

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Navigate to="/Lobby" replace />} />
        <Route path="/Lobby" element={<Lobby />} />
        <Route path="/game" element={<Game />} />
        <Route path="*" element={<Navigate to="/Lobby" replace />} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
