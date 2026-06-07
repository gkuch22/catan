import './controll_panel.css';
import * as GameConfig from './GameConfig.ts'
import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { GameSocket, type GameEvent } from './socket.ts';
import { EventOrganizer } from './event_orginizer.ts';
import type { NextEventResponse } from './messages/responses/NextEventResponse.ts';
// import { NextEventRequest } from './messages/requests/NextEventRequest.ts';
import { TurnPhase } from './messages/requests/TurnPhase.ts';
import { StartTimerResponse } from './messages/responses/StartTimerResponse.ts';
import { EventType } from './messages/responses/EventType.ts';
import type { DiceResponse } from './messages/responses/DiceResponse.ts';
import type { GameSyncResponse } from './messages/responses/GameSyncResponse.ts';
import { AbstractRequest } from './messages/requests/AbstractRequests.ts';
import { applyTurnSnapshot, getTurnRequestMetadata } from '../turnSnapshot.ts';

// create enum based on this java code
export const FinishTurnResponseType = {
    OK: "OK",
    TURN_ID_MISMATCH: "TURN_ID_MISMATCH",
    NOT_YOUR_TURN: "NOT_YOUR_TURN",
    PHASE_MISMATCH: "PHASE_MISMATCH"
} as const

export type FinishTurnResponseType =
  (typeof FinishTurnResponseType)[keyof typeof FinishTurnResponseType]

function getLocalPlayerForCurrentTurn(): string | null {
  const playerId = localStorage.getItem('playerId') ?? ''
  const currentPlayerId = localStorage.getItem('currentPlayer') ?? ''

  if (!playerId || playerId !== currentPlayerId) {
    return null
  }

  return playerId
}

const DIE_PIP_LAYOUTS: Record<number, number[]> = {
  1: [4],
  2: [0, 8],
  3: [0, 4, 8],
  4: [0, 2, 6, 8],
  5: [0, 2, 4, 6, 8],
  6: [0, 2, 3, 5, 6, 8],
}

const PLAYER_DICE_CLASSES: Record<string, string> = {
  RED: 'dice-panel--player-red',
  GREEN: 'dice-panel--player-green',
  BLUE: 'dice-panel--player-blue',
  YELLOW: 'dice-panel--player-yellow',
}

type DicePromptEvent = {
  currentPlayerId?: string | null
  currentTurnId?: number | string | null
}

type DicePromptRequest = {
  playerId: string
  turnId: number
  turnPhase: TurnPhase
}


export default function ControlPanel() {
    const navigate = useNavigate()
    const [timerDurationMs, setTimerDurationMs] = useState(0)
    const [timerStartPointMs, setTimerStartPointMs] = useState(0)
    const [timeLeftMs, setTimeLeftMs] = useState(0)
    const [isTimerActive, setIsTimerActive] = useState(false)
    const [isDicePromptActive, setIsDicePromptActive] = useState(false)
    const [diceResult, setDiceResult] = useState<{ firstDie: number; secondDie: number; total: number } | null>(null)
    const [dicePlayerColor, setDicePlayerColor] = useState<string | null>(null)
    const latestTimerStartPointRef = useRef(0)
    const dicePromptRequestRef = useRef<DicePromptRequest | null>(null)

    const publish = (destination: string, body: AbstractRequest) => {
        if (gameSocketRef.current?.publish(destination, body)) {
          return true
        }
        return false
      }


    const gameSocketRef = useRef<GameSocket | null>(null);

    const applyTimerPayload = (event: StartTimerResponse) => {
      const serverStartPointMs = Number(event.startPoint ?? 0)
      const durationMs = Math.max(0, Number(event.duration ?? 0))
      const nowMs = Date.now()

      const remainingMs = durationMs
      const localStartPointMs = nowMs

      setTimerStartPointMs(localStartPointMs)
      setTimerDurationMs(durationMs)
      setTimeLeftMs(remainingMs)
      setIsTimerActive(remainingMs > 0)
      latestTimerStartPointRef.current = serverStartPointMs
    }

    const applySyncTimerPayload = (event: GameSyncResponse) => {
      const syncData = event.syncData
      if (!syncData) {
        setTimeLeftMs(0)
        setIsTimerActive(false)
        return
      }

      const remainingMs = Math.max(0, Number(syncData.remainingTime ?? 0))
      const nowMs = Date.now()

      setTimerStartPointMs(nowMs)
      setTimerDurationMs(remainingMs)
      setTimeLeftMs(remainingMs)
      setIsTimerActive(remainingMs > 0)
      latestTimerStartPointRef.current = Number(syncData.startTime ?? 0)
    }

    const applySyncActionState = (event: GameSyncResponse) => {
      const diceRoll = event.diceRoll
      if (diceRoll) {
        setDicePlayerColor(diceRoll.playerColor ?? null)
        setDiceResult({
          firstDie: Number(diceRoll.firstDie ?? 0),
          secondDie: Number(diceRoll.secondDie ?? 0),
          total: Number(diceRoll.total ?? 0),
        })
      } else {
        setDiceResult(null)
      }

      if (event.turnPhase === TurnPhase.DICE_ACTION) {
        if (diceRoll) {
          clearDicePrompt()
        } else {
          applyDicePrompt(event)
        }
        return
      }

      clearDicePrompt()
    }

    const clearDicePrompt = () => {
      dicePromptRequestRef.current = null
      setIsDicePromptActive(false)
    }

    const applyDicePrompt = (event: DicePromptEvent) => {
      const localPlayerId = localStorage.getItem('playerId') ?? ''
      const turnId = Number(event.currentTurnId ?? -1)
      const isActive = Boolean(
        localPlayerId
          && event.currentPlayerId
          && localPlayerId === event.currentPlayerId
          && Number.isFinite(turnId)
          && turnId >= 0
      )

      setDiceResult(null)
      setIsDicePromptActive(isActive)
      dicePromptRequestRef.current = isActive
        ? { playerId: localPlayerId, turnId, turnPhase: TurnPhase.DICE_ACTION }
        : null
    }

    const finishGame = () => {
      // localStorage.setItem(FINISH_PAYLOAD_STORAGE_KEY, JSON.stringify(event))
      setIsTimerActive(false)
      clearDicePrompt()
      navigate('/finish', { replace: true })
    }


    const eventOrganizerRef = useRef(
        new EventOrganizer({
            [EventType.TURN_ADVANCED] : (event:NextEventResponse) => {
                console.log('Turn finished event received:', event)
                // You can add additional logic here to update the UI or state based on the event        
                if (event.status.toLocaleLowerCase() === FinishTurnResponseType.TURN_ID_MISMATCH.toLocaleLowerCase() || 
                  event.status.toLocaleLowerCase() === FinishTurnResponseType.PHASE_MISMATCH.toLocaleLowerCase()
                ) {
                  // reload a page to get the latest game state from the server
                  console.log('Version mismatch, reloading page to get latest game state')
                  window.location.reload()
                  return
                }else if (event.status.toLocaleLowerCase() === FinishTurnResponseType.NOT_YOUR_TURN.toLocaleLowerCase()) {
                
                }else if (event.status.toLocaleLowerCase() === FinishTurnResponseType.OK.toLocaleLowerCase()) {
                  console.log('Turn finished successfully, updated version and current player')
                }

                applyTurnSnapshot(event)
                setDicePlayerColor(event.playerColor ?? null)
                if (event.turnPhase === TurnPhase.DICE_ACTION) {
                  applyDicePrompt(event)
                } else {
                  clearDicePrompt()
                  setDiceResult(null)
                }
            },
            [EventType.TIMER_STARTED]: (rawEvent:StartTimerResponse) => {
              const event = rawEvent as StartTimerResponse
                applyTimerPayload(event)
            },
            [EventType.DICE_ROLLED]: (rawEvent) => {
              const event = rawEvent as DiceResponse
              setDicePlayerColor(event.playerColor ?? null)
              clearDicePrompt()
              setDiceResult({
                firstDie: Number(event.firstDie ?? 0),
                secondDie: Number(event.secondDie ?? 0),
                total: Number(event.total ?? 0),
              })
              console.log('Dice event received:', event)
            },
            [EventType.DICE_TOBE_ROLLED]: (rawEvent) => {
              const event = rawEvent as DiceResponse
              setDicePlayerColor(event.playerColor ?? null)
              applyDicePrompt(event)
              console.log('Dice event received:', event)
            },
            [EventType.GAME_SYNC]: (rawEvent) => {
              const event = rawEvent as GameSyncResponse
              applyTurnSnapshot(event)
              applySyncTimerPayload(event)
              applySyncActionState(event)
            },
            [EventType.GAME_FINISHED]: (_rawEvent) => {
              finishGame()
            },
        })
    )


    useEffect(() => {
        gameSocketRef.current = new GameSocket();
        gameSocketRef.current.connect({
            onConnected: () => console.log('Game socket connected'),
            onDisconnected: () => console.log('Game socket disconnected'),
            onStatus: (status) => console.log('Game socket status:', status),
            onEvent: (event: GameEvent) => {
                eventOrganizerRef.current.handle(event)
            }
        });

        return () => {
            gameSocketRef.current?.disconnect();
        };
    }, []);

    useEffect(() => {
      if (!isTimerActive) {
        return
      }

      const interval = window.setInterval(() => {
        const remaining = Math.max(0, timerStartPointMs + timerDurationMs - Date.now())
        setTimeLeftMs(remaining)

        // The server owns event completion. Keep showing 00:00 until the next
        // timer/sync event arrives.
      }, 100)

      return () => {
        window.clearInterval(interval)
      }
    }, [isTimerActive, timerDurationMs, timerStartPointMs])

    const formatTime = (ms: number): string => {
      const totalSeconds = Math.ceil(ms / 1000)
      const minutes = Math.floor(totalSeconds / 60)
      const seconds = totalSeconds % 60
      return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
    }

    const timerDisplay = isTimerActive ? formatTime(timeLeftMs) : '--:--'
    const dicePlayerClass = dicePlayerColor ? PLAYER_DICE_CLASSES[dicePlayerColor] ?? '' : ''

    const handleDiceClick = () => {
        if (!isDicePromptActive) {
          return
        }

        const request = dicePromptRequestRef.current
        if (!request) {
          return
        }

        publish(GameConfig.GAME_NEXT_EVENT, new AbstractRequest(request.playerId, request.turnId, request.turnPhase));
    }

    const handleNextMove = () => {
        const playerId = getLocalPlayerForCurrentTurn()
        if (!playerId) {
          return
        }

        const { turnId, turnPhase } = getTurnRequestMetadata()
        if (!turnPhase) {
          return
        }
        console.log('Finish turn clicked, playerId:', playerId, 'turnId:', turnId);
        publish(GameConfig.GAME_NEXT_EVENT, new AbstractRequest(playerId, turnId, turnPhase as TurnPhase));
    }

    const renderDie = (value: number | null, animated: boolean, label: string) => {
      const activePips = value == null ? [] : (DIE_PIP_LAYOUTS[value] ?? [])

      return (
        <div className={`dice-face${animated ? ' dice-face--animated' : ''}`} aria-label={label}>
          {Array.from({ length: 9 }, (_, index) => (
            <span
              key={`${label}-${index}`}
              className={`die-pip${activePips.includes(index) ? ' die-pip--visible' : ''}${value == null ? ' die-pip--ghost' : ''}`}
            />
          ))}
        </div>
      )
    }

  return (
    <div className="control-panel-footer">
      <div className="control-panel-cluster">
        <div className="timer-card">
          <div className="timer-label">Turn Timer</div>
          <div className="timer-display" aria-live="polite" aria-label={`Time remaining: ${timerDisplay}`}>
            {timerDisplay}
          </div>
        </div>

        <button
          className={`dice-panel ${dicePlayerClass}${isDicePromptActive ? ' dice-panel--prompt' : ''}${diceResult ? ' dice-panel--rolled' : ''}`}
          type="button"
          onClick={handleDiceClick}
          disabled={!isDicePromptActive}
          aria-live="polite"
          aria-label={isDicePromptActive ? 'Roll dice' : 'Dice result'}
        >
          <div className="dice-panel__tray">
            {renderDie(diceResult?.firstDie ?? null, isDicePromptActive, 'First die')}
            {renderDie(diceResult?.secondDie ?? null, isDicePromptActive, 'Second die')}
          </div>
        </button>
      </div>

      <button
        className="control-panel-button"
        onClick={handleNextMove}
      >
        Next Event
      </button>
    </div>
  );
}
