import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { useEffect, useRef, useState } from 'react'
import * as GameConfig from '../control_pannel/GameConfig'
import type { PlayerStat } from './player_stats'
import './finish_page.css'

const PLAYER_COLOR_CLASS: Record<string, string> = {
  RED: 'finish-page__color--red',
  GREEN: 'finish-page__color--green',
  BLUE: 'finish-page__color--blue',
  YELLOW: 'finish-page__color--yellow',
}

const PLAYER_STATS_DESTINATION = '/app/playerStats'
const PLAYER_STATS_QUEUE = '/queue/stats'
const FINISH_STATUS_DESTINATION = '/app/finishStatus'
const FINISH_STATUS_QUEUE = '/queue/finish-status'
const EXIT_DESTINATION = '/app/game.exit'
const SHUTDOWN_SECONDS = 60

type FinishStatus = {
  serverTime: number
  finishedAtMs: number
  shutdownAtMs: number
}

function FinishPage() {
  const [players, setPlayers] = useState<PlayerStat[]>([])
  const [status, setStatus] = useState<'loading' | 'ready' | 'error'>('loading')
  const [errorMessage, setErrorMessage] = useState('')
  const [exitStatus, setExitStatus] = useState<'idle' | 'sending' | 'sent' | 'error'>('idle')
  const [secondsRemaining, setSecondsRemaining] = useState(SHUTDOWN_SECONDS)
  const clientRef = useRef<Client | null>(null)
  const serverTimeOffsetRef = useRef(0)
  const shutdownAtMsRef = useRef(0)
  const winner = players[0] ?? null
  const localPlayerId = localStorage.getItem('playerId') ?? ''
  const localPlayerWon = Boolean(winner?.id && winner.id === localPlayerId)

  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS(GameConfig.GAME_SOCKET_URL),
      reconnectDelay: 5000,
      onConnect: () => {
        clientRef.current = client
        client.subscribe(PLAYER_STATS_QUEUE, (message: IMessage) => {
          try {
            const stats = JSON.parse(message.body) as PlayerStat[]
            setPlayers(normalizePlayerStats(stats))
            setStatus('ready')
            setErrorMessage('')
          } catch (error) {
            console.error('Failed to parse final player stats:', error)
            setStatus('error')
            setErrorMessage('Could not read the final scoreboard.')
          }
        })

        client.subscribe(FINISH_STATUS_QUEUE, (message: IMessage) => {
          try {
            const finishStatus = JSON.parse(message.body) as FinishStatus
            serverTimeOffsetRef.current = Number(finishStatus.serverTime ?? Date.now()) - Date.now()
            shutdownAtMsRef.current = Number(finishStatus.shutdownAtMs ?? 0)
            setSecondsRemaining(calculateSecondsRemaining(shutdownAtMsRef.current, serverTimeOffsetRef.current))
          } catch (error) {
            console.error('Failed to parse finish status:', error)
          }
        })

        client.publish({ destination: PLAYER_STATS_DESTINATION, body: '{}' })
        client.publish({ destination: FINISH_STATUS_DESTINATION, body: '{}' })
      },
      onStompError: () => {
        setStatus('error')
        setErrorMessage('The server rejected the scoreboard request.')
      },
      onWebSocketError: () => {
        setStatus('error')
        setErrorMessage('Could not connect to the game server.')
      },
    })

    client.activate()

    return () => {
      clientRef.current = null
      client.deactivate()
    }
  }, [])

  useEffect(() => {
    const timerId = window.setInterval(() => {
      setSecondsRemaining((current) => {
        if (!shutdownAtMsRef.current) {
          return current
        }

        return calculateSecondsRemaining(shutdownAtMsRef.current, serverTimeOffsetRef.current)
      })
    }, 1000)

    return () => {
      window.clearInterval(timerId)
    }
  }, [])

  const requestExit = () => {
    const client = clientRef.current
    if (!client?.connected) {
      setExitStatus('error')
      return
    }

    setExitStatus('sending')
    client.publish({ destination: EXIT_DESTINATION, body: '{}' })
    setExitStatus('sent')
    setSecondsRemaining(0)
  }

  const exitButtonText = exitStatus === 'sent'
    ? 'Closed'
    : exitStatus === 'sending'
      ? 'Sending...'
      : 'Exit'

  const finishActions = (
    <div className="finish-page__actions">
      <button
        type="button"
        className="finish-page__exit-button"
        onClick={requestExit}
        disabled={exitStatus === 'sending' || exitStatus === 'sent'}
      >
        {exitButtonText}
      </button>
      <p className="finish-page__shutdown-note">
        {exitStatus === 'error'
          ? 'Could not send the exit message.'
          : exitStatus === 'sent'
            ? 'Server close requested.'
          : `Server closes automatically in ${secondsRemaining}s.`}
      </p>
    </div>
  )

  if (status !== 'ready') {
    return (
      <main className="finish-page">
        <section className="finish-page__header">
          <p className="finish-page__eyebrow">{status === 'error' ? 'Scoreboard unavailable' : 'Loading final scores'}</p>
          <h1>{status === 'error' ? 'Game Finished' : 'Final Scoreboard'}</h1>
          <p className="finish-page__score">{status === 'error' ? errorMessage : 'Collecting player stats...'}</p>
          {finishActions}
        </section>
      </main>
    )
  }

  if (!winner) {
    return (
      <main className="finish-page">
        <section className="finish-page__header">
          <p className="finish-page__eyebrow">Game Finished</p>
          <h1>No Scores</h1>
          <p className="finish-page__score">The final scoreboard is empty.</p>
          {finishActions}
        </section>
      </main>
    )
  }

  return (
    <main className="finish-page">
      <section className="finish-page__header">
        <div className={`finish-page__winner-token ${getPlayerColorClass(winner)}`} />
        <p className="finish-page__eyebrow">{localPlayerWon ? 'You won' : 'Winner'}</p>
        <h1>{winner.name}</h1>
        <p className="finish-page__score">{winner.totalPoints} points</p>
        {finishActions}
      </section>

      <section className="finish-page__scoreboard" aria-label="Final scoreboard">
        {players.map((player, index) => (
          <article
            key={player.id}
            className={`finish-page__row ${player.id === winner.id ? 'finish-page__row--winner' : ''}`}
          >
            <div className="finish-page__rank">{index + 1}</div>
            <div className={`finish-page__color ${getPlayerColorClass(player)}`} />
            <div className="finish-page__player">
              <div className="finish-page__name">{player.name}</div>
              <div className="finish-page__badges">
                {player.hasLongestRoad && <span>Longest Road</span>}
                {player.hasLargestArmy && <span>Largest Army</span>}
              </div>
            </div>
            <div className="finish-page__points">
              <strong>{player.totalPoints}</strong>
              <span>{player.visiblePoints} visible + {player.victoryPoints} victory points</span>
            </div>
          </article>
        ))}
      </section>
    </main>
  )
}

function normalizePlayerStats(stats: PlayerStat[]): PlayerStat[] {
  if (!Array.isArray(stats)) {
    return []
  }

  return stats
    .map((player) => ({
      ...player,
      visiblePoints: Number(player.visiblePoints ?? 0),
      victoryPoints: Number(player.victoryPoints ?? 0),
      totalPoints: Number(player.totalPoints ?? 0),
      hasLongestRoad: Boolean(player.hasLongestRoad),
      hasLargestArmy: Boolean(player.hasLargestArmy),
    }))
    .sort((left, right) => right.totalPoints - left.totalPoints || right.visiblePoints - left.visiblePoints)
}

function calculateSecondsRemaining(shutdownAtMs: number, serverTimeOffsetMs: number): number {
  if (!shutdownAtMs) {
    return SHUTDOWN_SECONDS
  }

  const estimatedServerTime = Date.now() + serverTimeOffsetMs
  return Math.max(0, Math.ceil((shutdownAtMs - estimatedServerTime) / 1000))
}

function getPlayerColorClass(player: PlayerStat): string {
  const color = player.color?.toUpperCase() ?? ''
  return PLAYER_COLOR_CLASS[color] ?? ''
}

export default FinishPage
