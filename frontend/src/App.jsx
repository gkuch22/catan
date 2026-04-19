import { useState, useEffect } from 'react'
import './App.css'

function Lobby() {
  const [playerName, setPlayerName] = useState('')
  const [players, setPlayers] = useState([])
  const [currentPlayer, setCurrentPlayer] = useState(null)
  const [ws, setWs] = useState(null)

  // Initialize WebSocket connection
  useEffect(() => {
    // TODO: Setup WebSocket connection to Spring server
    // const websocket = new WebSocket('ws://localhost:8080/ws/lobby')
    // 
    // websocket.onopen = () => {
    //   console.log('WebSocket connected')
    // }
    // 
    // websocket.onmessage = (event) => {
    //   const data = JSON.parse(event.data)
    //   // Handle incoming messages from server
    //   // Update players list, ready status, etc.
    //   console.log('Message from server:', data)
    // }
    // 
    // websocket.onerror = (error) => {
    //   console.error('WebSocket error:', error)
    // }
    // 
    // websocket.onclose = () => {
    //   console.log('WebSocket disconnected')
    // }
    // 
    // setWs(websocket)
    // 
    // return () => {
    //   if (websocket.readyState === WebSocket.OPEN) {
    //     websocket.close()
    //   }
    // }
  }, [])

  const handleSubmit = (e) => {
    e.preventDefault()
    if (playerName.trim()) {
      const newPlayer = {
        id: Date.now(),
        name: playerName,
        ready: false
      }
      setPlayers([...players, newPlayer])
      setCurrentPlayer(newPlayer.id)
      setPlayerName('')
      
      // TODO: Send player join message to Spring server via WebSocket
      // if (ws && ws.readyState === WebSocket.OPEN) {
      //   ws.send(JSON.stringify({
      //     type: 'PLAYER_JOINED',
      //     playerName: playerName,
      //     playerId: newPlayer.id
      //   }))
      // }
      
      console.log('Player joined:', playerName)
    }
  }

  const toggleReady = (playerId) => {
    setPlayers(players.map(player =>
      player.id === playerId ? { ...player, ready: !player.ready } : player
    ))

    // TODO: Send ready status update to Spring server
    // if (ws && ws.readyState === WebSocket.OPEN) {
    //   const player = players.find(p => p.id === playerId)
    //   ws.send(JSON.stringify({
    //     type: 'PLAYER_READY_CHANGED',
    //     playerId: playerId,
    //     ready: !player.ready
    //   }))
    // }
  }

  const removePlayer = (playerId) => {
    setPlayers(players.filter(player => player.id !== playerId))
    if (currentPlayer === playerId) {
      setCurrentPlayer(null)
    }

    // TODO: Send player leave message to Spring server
    // if (ws && ws.readyState === WebSocket.OPEN) {
    //   ws.send(JSON.stringify({
    //     type: 'PLAYER_LEFT',
    //     playerId: playerId
    //   }))
    // }
  }

  return (
    <div className="lobby-container">
      {/* Left Side - Login Form */}
      <div className="lobby-left">
        <div className="lobby-card">
          <h1>🎲 Catan</h1>
          <p className="subtitle">Join the Game</p>
          
          {currentPlayer === null ? (
            <form onSubmit={handleSubmit} className="login-form">
              <div className="form-group">
                <label htmlFor="playerName">What's your name?</label>
                <input
                  id="playerName"
                  type="text"
                  value={playerName}
                  onChange={(e) => setPlayerName(e.target.value)}
                  placeholder="Enter your name"
                  className="name-input"
                  autoFocus
                />
              </div>
              <button type="submit" className="submit-btn">
                Join Game
              </button>
            </form>
          ) : (
            <div className="welcome-message">
              <p>Welcome, <strong>{players.find(p => p.id === currentPlayer)?.name}!</strong></p>
              <p className="waiting-text">Waiting for other players...</p>
              <button 
                onClick={() => {
                  removePlayer(currentPlayer)
                  setCurrentPlayer(null)
                }}
                className="reset-btn"
              >
                Leave Game
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Right Side - Players List */}
      <div className="lobby-right">
        <div className="players-panel">
          <h2>Players in Lobby</h2>
          <div className="players-count">{players.length} / 4 players</div>
          
          <div className="players-list">
            {players.length === 0 ? (
              <p className="empty-state">No players yet. Be the first to join!</p>
            ) : (
              players.map(player => (
                <div key={player.id} className="player-item">
                  <div className="player-info">
                    <span className="player-name">{player.name}</span>
                    <label className="ready-checkbox">
                      <input
                        type="checkbox"
                        checked={player.ready}
                        onChange={() => toggleReady(player.id)}
                        disabled={currentPlayer !== player.id}
                      />
                      <span>Ready</span>
                    </label>
                  </div>
                  {currentPlayer === player.id && (
                    <span className="current-badge">You</span>
                  )}
                </div>
              ))
            )}
          </div>

          {players.length >= 2 && (
            <button 
              className="start-btn"
              onClick={() => {
                // TODO: Send start game message to Spring server
                // if (ws && ws.readyState === WebSocket.OPEN) {
                //   ws.send(JSON.stringify({
                //     type: 'START_GAME',
                //     playerIds: players.map(p => p.id)
                //   }))
                // }
                console.log('Game starting with players:', players)
              }}
            >
              Start Game
            </button>
          )}
        </div>
      </div>
    </div>
  )
}

export default Lobby
