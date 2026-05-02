import './App.css'
import { BrowserRouter, Routes, Route } from "react-router-dom";
import Game from "./Game.tsx";

function App() {

  return (
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<>hello</>} />
          <Route path="/game" element={<Game />} />
        </Routes>
      </BrowserRouter>
  );

}

export default App
