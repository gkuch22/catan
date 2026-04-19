import { useState, useEffect, useRef } from 'react'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs'
import './App.css'

function Lobby() {
  const [playerName, setPlayerName] = useState('')
  const [players, setPlayers] = useState([])
  const [currentPlayer, setCurrentPlayer] = useState(null)
  const [connected, setConnected] = useState(false)
  const stompClient = useRef(null)

  // Initialize STOMP connection on mount, disconnect on unmount
  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 5000,
      onConnect: () => {
        setConnected(true)
        // Receive all lobby broadcasts from server
        client.subscribe('/topic/lobby', (message) => {
          const event = JSON.parse(message.body)
          if (event.type === 'PLAYER_LIST' || event.type === 'GAME_STARTED') {
            setPlayers(event.players)
          }
        })
      },
      onDisconnect: () => setConnected(false),
      onStompError: (frame) => console.error('STOMP error:', frame),
    })

    client.activate()
    stompClient.current = client

    return () => client.deactivate()
  }, [])


  useEffect(() => {
    // Notify server that lobby is opened (to trigger initial player list broadcast)
    if (connected) {
      publish('/app/lobby.opened', {})
    }
  }, [connected])

  const publish = (destination, body) => {
    if (stompClient.current?.connected) {
      stompClient.current.publish({ destination, body: JSON.stringify(body) })
    }
  }

  const handleSubmit = (e) => {
    e.preventDefault()
    if (playerName.trim()) {
      const playerId = String(Date.now())
      setCurrentPlayer(playerId)
      setPlayerName('')
      publish('/app/lobby.join', { playerId, playerName: playerName.trim() })
    }
  }

  const toggleReady = (playerId) => {
    const player = players.find(p => p.id === playerId)
    if (player) {
      publish('/app/lobby.ready', { playerId, ready: !player.ready })
    }
  }

  const removePlayer = (playerId) => {
    publish('/app/lobby.leave', { playerId })
    if (currentPlayer === playerId) {
      setCurrentPlayer(null)
    }
  }

  return (
    <div className="lobby-container">
      {/* Left Side - Login Form */}
      <div className="lobby-left">
        <div className="lobby-card">
          <h1>🎲 Catan</h1>
          <p className="subtitle">Join the Game</p>
          <p className={`connection-status ${connected ? 'connected' : 'disconnected'}`}>
            {connected ? '● Connected' : '● Connecting…'}
          </p>
          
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
                publish('/app/lobby.start', { playerIds: players.map(p => p.id) })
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
