import { useEffect, useMemo, useRef, useState } from 'react'
import { QRCodeSVG } from 'qrcode.react'
import { LobbyEventType, LobbySocket, PlayerLobbyState } from './LobbySocket.ts'
import './Lobby.css'
import { EventOrganizer } from './LobbyEventOrginizer.ts'
import * as LobbyConfig from './LobbyConfig.ts'
import type { JoinResponse } from './LobbyMessages/Responses/JoinResponse.ts'
import { AbstractRequest } from './LobbyMessages/Requests/AbstractRequest.ts'
import { JoinRequest } from './LobbyMessages/Requests/JoinRequest.ts'
import type { PageOpenResponse } from './LobbyMessages/Responses/PageOpenResponse.ts'
import type { LeaveResponse } from './LobbyMessages/Responses/LeaveResponse.ts'
import type { ReadyResponse } from './LobbyMessages/Responses/ReadyResponse.ts'
import type { GameStartedResponse } from './LobbyMessages/Responses/GameStarteResponse.ts'
import { applyTurnSnapshot } from '../turnSnapshot.ts'
import { copyTextToClipboard } from '../clipboard.ts'
import lobbyBackground from '../assets/lobby_background.png'

function Lobby() {
  const [playerName, setPlayerName] = useState('')
  const [players, setPlayers] = useState<PlayerLobbyState[]>([])
  const [currentPlayerId, setCurrentPlayerId] = useState<string | null>(null)
  const [connected, setConnected] = useState(false)
  const [statusMessage, setStatusMessage] = useState('Connecting to lobby server...')
  const [exitStatus, setExitStatus] = useState<'idle' | 'closed' | 'error'>('idle')
  const lobbySocketRef = useRef<LobbySocket | null>(null)
  const currentPlayerIdRef = useRef<string | null>(null)
  const pendingJoinNameRef = useRef<string | null>(null)

  useEffect(() => {
    currentPlayerIdRef.current = currentPlayerId
  }, [currentPlayerId])

  const currentPlayer = useMemo(
    () => players.find((player) => player.id === currentPlayerId) ?? null,
    [players, currentPlayerId],
  )

  const [shareUrl, setShareUrl] = useState('')
  const [shareHost, setShareHost] = useState('')
  const [copyFeedback, setCopyFeedback] = useState('')

  const handleCopyShareAddress = async () => {
    if (!shareHost) {
      return
    }

    try {
      await copyTextToClipboard(shareHost)
      setCopyFeedback('Copied')
    } catch (error) {
      console.error('Unable to copy lobby address', error)
      setCopyFeedback('Copy failed')
    }

    window.setTimeout(() => setCopyFeedback(''), 1400)
  }

  useEffect(() => {
    const fetchShareInfo = async () => {
      try {
        const response = await fetch('/api/lobby/share')
        if (!response.ok) {
          throw new Error('Failed to load lobby share info')
        }

        const data = await response.json() as { host?: string; url?: string }
        if (data.url) {
          setShareUrl(data.url)

          try {
            const parsedUrl = new URL(data.url)
            const port = parsedUrl.port
            setShareHost(port ? `${parsedUrl.hostname}:${port}` : parsedUrl.hostname)
          } catch {
            setShareHost(data.host ?? data.url.replace(/^https?:\/\//, ''))
          }
        }
      } catch (error) {
        console.error('Unable to load lobby share info', error)
      }
    }

    void fetchShareInfo()
  }, [])

  const publish = (destination: string, body: AbstractRequest) => {
    if (lobbySocketRef.current?.publish(destination, body)) {
      return true
    }
    setStatusMessage('Still connecting... please try again')
    return false
  }
  
  const eventOrganizerRef = useRef(
    new EventOrganizer({
      [LobbyEventType.JOIN]: (event: JoinResponse) => {
        // update player list and set current player id if the event is for the current player
        console.log(event);
        if (event.status === 'error') {
          setStatusMessage(event.status)
          return
        }

        if (pendingJoinNameRef.current !== event.playerName) {
          return
        }

        console.log('Received JOIN event:', event.playerId, event.playerName, event.status, event.type)
        localStorage.setItem('playerId',event.playerId);
        publish(LobbyConfig.LOBBY_ACK_URL,new JoinRequest(event.playerName,event.playerId))
        // setPlayers((prev) => [...prev, new PlayerLobbyState(event.playerId, event.playerName, false)])
        // JOIN is broadcast to all clients; only set current player for this browser session.
        // const localPlayerId = localStorage.getItem('playerId')
        // if (event.itsYou == true) {
        //   localStorage.setItem('playerId',event.playerId);
        //   setCurrentPlayerId(event.playerId)
        // }
      },
      [LobbyEventType.ACK] : (event: JoinResponse) =>{
        if (event.status === 'error') {
          setStatusMessage(event.status)
          return
        }
        pendingJoinNameRef.current = null
        console.log('Received ack event:', event.playerId, event.playerName, event.status, event.type)
        setPlayers((prev) => [...prev, new PlayerLobbyState(event.playerId, event.playerName, false)])
        const localPlayerId = localStorage.getItem('playerId')
        if (localPlayerId === event.playerId) {
          setCurrentPlayerId(event.playerId)
        }

      },
      [LobbyEventType.PAGE_OPENED]: (event:PageOpenResponse) => {
        // update player ready status in the player list
        console.log('Received PAGE_OPENED event:', event.currentPlayer, event.players, event.status, event.type)
        setPlayers(event.players.map((player) => new PlayerLobbyState(player.id, player.name, player.ready)))
        // update current player and forbid joining
        if (event.currentPlayer && event.currentPlayer.id==localStorage.getItem('playerId')) {
          setCurrentPlayerId(event.currentPlayer.id)
        }
      },
      [LobbyEventType.LEAVE]: (event: LeaveResponse) => {
        console.log('Received LEAVE event:', event.playerId,currentPlayerIdRef.current, event.status, event.type)
        if (event.status === 'ok') {
          setPlayers((prev) => prev.filter((player) => player.id !== event.playerId))
          if(event.playerId === currentPlayerIdRef.current) {
            setCurrentPlayerId(null)
            localStorage.removeItem('playerId')
          }
        }
      },
      [LobbyEventType.READY]: (event: ReadyResponse) => {
        console.log('Received READY event:', event.status, event.type)
        if (event.status === 'ok') {
          console.log('Toggling ready status for playerId:', event.playerId)
          setPlayers((prev) =>
            prev.map((player) =>
              player.id === event.playerId ? new PlayerLobbyState(player.id, player.name, !player.ready) : player,
            )
          )
        }
      },
      [LobbyEventType.START]: (event: GameStartedResponse) => {
        console.log('Received GAME_STARTED event:', event.status, event.type)
        if (event.status === 'ok' && event.playerIds.includes(currentPlayerIdRef.current ?? '')) {
          localStorage.clear()
          localStorage.setItem('playerId', currentPlayerIdRef.current ?? '')
          applyTurnSnapshot(event)
          window.location.href = '/game'
        } else if (event.status === 'error') {
          setStatusMessage('Only the player can start a game')
        }
      },
    }),
  )

  useEffect(() => {
    const lobbySocket = new LobbySocket(LobbyConfig.LOBBY_SOCKET_URL)
    lobbySocketRef.current = lobbySocket

    lobbySocket.connect({
      onConnected: () => {
        setConnected(true)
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
    const trimmed = playerName.trim()
    const name = trimmed.charAt(0).toUpperCase() + trimmed.slice(1)

    // DOTO: add simple front side validation checks for player name
    if (name.length === 0) {
      setStatusMessage('Player name cannot be empty')
      return
    }
    // generate sha256 hash of the name+timestamp to use as player id;
    // const playerId = crypto.randomUUID()

    pendingJoinNameRef.current = name
    localStorage.removeItem('playerId')
    publish(LobbyConfig.LOBBY_JOIN_URL, new JoinRequest(name))
  }

  const handleToggleReady = (playerId: string) => {
    console.log('Toggling ready for playerId:', playerId)
    if (playerId !== currentPlayer?.id) {
      return
    }

    publish(LobbyConfig.LOBBY_READY_URL, new AbstractRequest(playerId))
  }

  const handleLeave = () => {
    if (!currentPlayer) {
      return
    }
    localStorage.removeItem('playerId')
    publish(LobbyConfig.LOBBY_LEAVE_URL, new AbstractRequest(currentPlayer.id))
  }

  const handleStart = () => {
    if (!currentPlayer) {
      return
    }
    publish(LobbyConfig.LOBBY_START_URL, new AbstractRequest(currentPlayer.id))
  }

  const handleExit = () => {
    if (lobbySocketRef.current?.publish(LobbyConfig.SERVER_EXIT_URL, new AbstractRequest(currentPlayerId ?? ''))) {
      setExitStatus('closed')
      return
    }

    setExitStatus('error')
    setStatusMessage('Could not send exit request')
  }

  const canStart = useMemo(() => players.length >= 1 && players.every((player) => player.ready), [players])

  const connectionPill = (
    <p className={`conn ${connected ? 'ok' : 'bad'}`}>
      {connected ? 'Online' : 'Offline'} - {statusMessage}
    </p>
  )

  return (
    <div
      className="lobby-shell"
      style={{
        backgroundImage: `linear-gradient(135deg, rgba(255, 255, 255, 0.16), rgba(255, 255, 255, 0.08)), url(${lobbyBackground})`,
        backgroundSize: 'cover',
        backgroundPosition: 'center',
        backgroundRepeat: 'no-repeat',
      }}
    >
      <section className="card card-join">
        <h1>Catan</h1>

        {!currentPlayer ? (
          <form className="join-form"
          onSubmit={(e) => {
            e.preventDefault();
            handleJoin();
          }}>
            <div className="form-head">
              <label htmlFor="name">Player name</label>
              {connectionPill}
            </div>
            <input
              id="name"
              value={playerName}
              onChange={(e) => {
                const value = e.target.value
                setPlayerName(value.charAt(0).toUpperCase() + value.slice(1))
              }}
              placeholder="Type your nickname"
              autoComplete="off"
              maxLength={24}
            />
            <button type="submit">
              Join lobby
            </button>
          </form>
        ) : (
          <div className="joined">
            <div className="form-head form-head--solo">
              {connectionPill}
            </div>
            <p>
              Welcome, <strong>{currentPlayer?.name}</strong>
            </p>
            <button type="button" className="ghost" onClick={handleLeave}>
              Leave lobby
            </button>
          </div>
        )}

        {shareUrl && (
          <div className="share-card">
            <div className="share-copy">
              <p className="share-label">Join from another device</p>
              <div className="share-host-row">
                <p className="share-host">{shareHost}</p>
                <button type="button" className="copy-button" onClick={handleCopyShareAddress}>
                  {copyFeedback || 'Copy'}
                </button>
              </div>
            </div>
            <div className="qr-wrapper">
              <QRCodeSVG value={shareUrl} size={148} level="M" fgColor="#3d2a13" bgColor="#fffefb" includeMargin />
            </div>
          </div>
        )}
      </section>

      <section className="card card-players">
        <div className="players-head">
          <h2>Players ({players.length}/4)</h2>
          <button type="button" onClick={handleStart} disabled={!canStart || !connected || !currentPlayer}>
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
                  <div className="player-identity">
                    <span className="player-avatar">{player.name.trim().charAt(0) || '?'}</span>
                    <div>
                      <p className="name">{player.name}</p>
                      {isCurrent && <span className="you">You</span>}
                    </div>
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

        <div className="players-foot">
          <button
            type="button"
            className="lobby-exit-button"
            onClick={handleExit}
            disabled={exitStatus === 'closed'}
          >
            {exitStatus === 'closed' ? 'Closed' : 'Exit'}
          </button>
        </div>
      </section>
    </div>
  )
}

export default Lobby
