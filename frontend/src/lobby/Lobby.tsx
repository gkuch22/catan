import { useEffect, useRef, useState } from 'react'
import { LobbyEventType, LobbySocket, Player } from './LobbySocket.ts'
import './Lobby.css'
import { EventOrganizer } from './LobbyEventOrginizer.ts'
import * as LobbyConfig from './LobbyConfig.ts'
import type { JoinResponse } from './LobbyMessages/Responses/JoinResponse.ts'
import type { AbstractRequest } from './LobbyMessages/Requests/AbstractRequest.ts'
import { JoinRequest } from './LobbyMessages/Requests/JoinRequest.ts'
import type { PageOpenResponse } from './LobbyMessages/Responses/PageOpenResponse.ts'
import { OpenPageRequest } from './LobbyMessages/Requests/OpenPageRequest.ts'
import { LeaveRequest } from './LobbyMessages/Requests/LeaveRequest.ts'
import type { LeaveResponse } from './LobbyMessages/Responses/LeaveResponse.ts'


function Lobby() {
  const [playerName, setPlayerName] = useState('')
  const [players, setPlayers] = useState<Player[]>([])
  const [currentPlayer, setCurrentPlayer] = useState<Player | null>(null)
  const [connected, setConnected] = useState(false)
  const [statusMessage, setStatusMessage] = useState('Connecting to lobby server...')
  const lobbySocketRef = useRef<LobbySocket | null>(null)
  const currentPlayerRef = useRef<Player | null>(null)

  useEffect(() => {
    currentPlayerRef.current = currentPlayer
  }, [currentPlayer])


  
  const eventOrganizerRef = useRef(
    new EventOrganizer({
      [LobbyEventType.JOIN]: (event: JoinResponse) => {
        // update player list and set current player id if the event is for the current player
        if (event.status === 'error') {
          setStatusMessage("Player with such name already exists")
          return
        }
        console.log('Received JOIN event:', event.playerId, event.playerName, event.status, event.type)
        setPlayers((prev) => [...prev, new Player(event.playerId, event.playerName, false)])
        // JOIN is broadcast to all clients; only set current player for this browser session.
        const localPlayerId = localStorage.getItem('playerId')
        if (localPlayerId && event.playerId === localPlayerId) {
          setCurrentPlayer(new Player(event.playerId, event.playerName, false))
        }
      },
      [LobbyEventType.PAGE_OPENED]: (event:PageOpenResponse) => {
        // update player ready status in the player list
        console.log('Received PAGE_OPENED event:', event.currentPlayer, event.players, event.status, event.type)
        setPlayers(event.players.map((player) => new Player(player.id, player.name, player.ready)))
        // update current player and forbid joining
        if (event.currentPlayer && event.currentPlayer.id==localStorage.getItem('playerId')) {
          setCurrentPlayer(new Player(event.currentPlayer.id, event.currentPlayer.name, event.currentPlayer.ready))
        }
      },
      [LobbyEventType.LEAVE]: (event: LeaveResponse) => {
        console.log('Received LEAVE event:', event.playerId,currentPlayerRef.current?.id, event.status, event.type)
        if (event.status === 'ok') {
          setPlayers((prev) => prev.filter((player) => player.id !== event.playerId))
          if(event.playerId === currentPlayerRef.current?.id) {
            setCurrentPlayer(null)
            localStorage.removeItem('playerId')
          }
        }
      }
    }),
  )

  const publish = (destination: string, body: AbstractRequest) => {
    if (lobbySocketRef.current?.publish(destination, body)) {
      return true
    }
    setStatusMessage('Still connecting... please try again')
    return false
  }

  useEffect(() => {
    const lobbySocket = new LobbySocket(LobbyConfig.LOBBY_SOCKET_URL)
    lobbySocketRef.current = lobbySocket

    lobbySocket.connect({
      onConnected: () => {
        setConnected(true)
        const playerId: string = localStorage.getItem('playerId') ?? '';
        // send page open event to get current lobby state
        lobbySocket.publish(LobbyConfig.LOBBY_OPENED_URL, new OpenPageRequest(playerId))
      },
      onDisconnected: () => setConnected(false),
      onStatus: (status) => setStatusMessage(status),
      onEvent: (event) => {
        eventOrganizerRef.current.handle(event)
      },
    })

    return () => {
      lobbySocket.disconnect()
    }
  }, [])

  const handleJoin = () => {
    const name = playerName.trim()

    // DOTO: add simple front side validation checks for player name
    if (name.length === 0) {
      setStatusMessage('Player name cannot be empty')
      return
    }
    localStorage.setItem('playerId', name)
    publish(LobbyConfig.LOBBY_JOIN_URL, new JoinRequest(name))
  }

  const handleToggleReady = (playerId: string) => {
    const player = players.find((entry) => entry.id === playerId)
    if (!player) {
      return
    }
    publish(LobbyConfig.LOBBY_READY_URL, { playerId, ready: !player.ready })
  }

  const handleLeave = () => {
    if (!currentPlayer) {
      return
    }
    localStorage.removeItem('playerId')
    publish(LobbyConfig.LOBBY_LEAVE_URL, new LeaveRequest(currentPlayer.id))
    // if (sent) {
    //   setCurrentPlayerId(null)
    //   setStatusMessage('You left the lobby')
    // }
  }

  const handleStart = () => {
    publish(LobbyConfig.LOBBY_START_URL, { playerIds: players.map((player) => player.id) })
  }

  // const currentPlayer = useMemo(
  //   () => players.find((player) => player.id === currentPlayerId) ?? null,
  //   [players, currentPlayerId],
  // )

  const canStart = players.length >= 2 && players.every((player) => player.ready)

  return (
    <div className="lobby-shell">
      <section className="card card-join">
        <h1>Catan Lobby</h1>
        <p className="subtitle">Create your seat, ready up, and start when everyone is ready.</p>
        <p className={`conn ${connected ? 'ok' : 'bad'}`}>
          {connected ? 'Online' : 'Offline'} - {statusMessage}
        </p>

        {!currentPlayer ? (
          <form className="join-form">
            <label htmlFor="name">Player name</label>
            <input
              id="name"
              value={playerName}
              onChange={(e) => setPlayerName(e.target.value)}
              placeholder="Type your nickname"
              autoComplete="off"
              maxLength={24}
            />
            <button type="button" onClick={handleJoin}> 
              Join lobby
            </button>
          </form>
        ) : (
          <div className="joined">
            <p>
              Welcome, <strong>{currentPlayer?.name}</strong>
            </p>
            <button type="button" className="ghost" onClick={handleLeave}>
              Leave lobby
            </button>
          </div>
        )}
      </section>

      <section className="card card-players">
        <div className="players-head">
          <h2>Players ({players.length}/4)</h2>
          <button type="button" onClick={handleStart} disabled={!canStart || !connected}>
            Start game
          </button>
        </div>

        <ul className="players-list">
          {players.length === 0 ? (
            <li className="empty">Lobby is empty. Join first.</li>
          ) : (
            players.map((player) => {
              const isCurrent = player.id === currentPlayer?.id
              return (
                <li key={player.id} className="player-row">
                  <div>
                    <p className="name">{player.name}</p>
                    {isCurrent && <span className="you">You</span>}
                  </div>

                  <label>
                    <input
                      type="checkbox"
                      checked={player.ready}
                      onChange={() => handleToggleReady(player.id)}
                      disabled={!isCurrent || !connected}
                    />
                    Ready
                  </label>
                </li>
              )
            })
          )}
        </ul>
      </section>
    </div>
  )
}

export default Lobby
