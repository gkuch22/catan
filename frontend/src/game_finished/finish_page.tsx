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
          : `Server closes automatically in ${secondsRemaining}s`}
      </p>
    </div>
  )

  if (status !== 'ready') {
    return (
      <main className="finish-page">
        {finishActions}
        <section className="finish-page__hero finish-page__hero--plain">
          <p className="finish-page__eyebrow">{status === 'error' ? 'Scoreboard unavailable' : 'Final scoreboard'}</p>
          <h1>{status === 'error' ? 'Game Finished' : 'Counting Points'}</h1>
          <p className="finish-page__note">{status === 'error' ? errorMessage : 'Collecting player stats...'}</p>
          {status !== 'error' && <span className="finish-page__spinner" />}
        </section>
      </main>
    )
  }

  if (!winner) {
    return (
      <main className="finish-page">
        {finishActions}
        <section className="finish-page__hero finish-page__hero--plain">
          <p className="finish-page__eyebrow">Game Finished</p>
          <h1>No Scores</h1>
          <p className="finish-page__note">The final scoreboard is empty.</p>
        </section>
      </main>
    )
  }

  return (
    <main className="finish-page">
      {finishActions}

      <section className={`finish-page__hero ${getPlayerColorClass(winner)}`}>
        <div className="finish-page__winner-token">
          <TrophyIcon />
        </div>
        <p className="finish-page__eyebrow">{localPlayerWon ? 'You won' : 'Winner'}</p>
        <h1>{winner.name}</h1>
        <p className="finish-page__score">
          <strong>{winner.totalPoints}</strong>
          <span>points</span>
        </p>
      </section>

      <section className="finish-page__scoreboard" aria-label="Final scoreboard">
        {players.map((player, index) => (
          <article
            key={player.id}
            style={{ animationDelay: `${120 + index * 90}ms` }}
            className={[
              'finish-page__row',
              getPlayerColorClass(player),
              player.id === winner.id ? 'finish-page__row--winner' : '',
            ].join(' ')}
          >
            <div className={`finish-page__rank ${getRankClass(index)}`}>{index + 1}</div>
            <div className="finish-page__color">{player.name.trim().charAt(0) || '?'}</div>
            <div className="finish-page__player">
              <div className="finish-page__name">{player.name}</div>
              <div className="finish-page__badges">
                {player.hasLongestRoad && (
                  <span className="finish-page__badge">
                    <RoadIcon />
                    Longest Road
                  </span>
                )}
                {player.hasLargestArmy && (
                  <span className="finish-page__badge">
                    <ArmyIcon />
                    Largest Army
                  </span>
                )}
              </div>
            </div>
            <div className="finish-page__points">
              <span>{player.visiblePoints} visible + {player.victoryPoints} hidden</span>
              <strong>{player.totalPoints}</strong>
            </div>
          </article>
        ))}
      </section>
    </main>
  )
}

function TrophyIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        fill="currentColor"
        d="M18 4h2.2c.5 0 .8.4.8.8v1.4c0 2.5-1.8 4.6-4.2 5.1a5.3 5.3 0 0 1-3.3 2.5v2.7h2.3c.6 0 1 .4 1 1V19h1.7c.5 0 .9.4.9.9s-.4.9-.9.9H5.5a.9.9 0 0 1 0-1.8h1.7v-1.5c0-.6.4-1 1-1h2.3v-2.7a5.3 5.3 0 0 1-3.3-2.5C4.8 10.8 3 8.7 3 6.2V4.8c0-.4.3-.8.8-.8H6V3c0-.6.4-1 1-1h10c.6 0 1 .4 1 1v1ZM6 6H4.8v.2c0 1.4.9 2.6 2.1 3.1A9.6 9.6 0 0 1 6 6Zm12 0a9.6 9.6 0 0 1-.9 3.3 3.4 3.4 0 0 0 2.1-3.1V6H18Z"
      />
    </svg>
  )
}

function RoadIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        fill="currentColor"
        d="M9.2 3h5.6l3.6 18h-4.1l-.5-3.4h-3.6L9.7 21H5.6L9.2 3Zm2 4.6-.5 3.2h2.6l-.5-3.2h-1.6Zm-.9 5.6-.5 3h4.4l-.5-3h-3.4Z"
      />
    </svg>
  )
}

function ArmyIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        fill="currentColor"
        d="M12 2.2 20 5v6.3c0 4.7-3.2 9-8 10.5-4.8-1.5-8-5.8-8-10.5V5l8-2.8Zm0 3.4L7 7.3v4c0 3.3 2 6.4 5 7.7 3-1.3 5-4.4 5-7.7v-4l-5-1.7Z"
      />
    </svg>
  )
}

function getRankClass(index: number): string {
  if (index === 0) {
    return 'finish-page__rank--gold'
  }
  if (index === 1) {
    return 'finish-page__rank--silver'
  }
  if (index === 2) {
    return 'finish-page__rank--bronze'
  }
  return ''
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
