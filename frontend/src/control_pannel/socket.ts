import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import * as GameConfig from './GameConfig.ts'
import { AbstractResponse } from './messages/responses/abstract_response.ts'
import { AbstractRequest } from '../lobby/LobbyMessages/Requests/AbstractRequest.ts'
import { GameReadyRequest } from './messages/requests/GameReadyRequest.ts'
import { EventType, type EventType as GameEventType } from './messages/responses/EventType.ts'
import { applyTurnSnapshot, reloadOnTurnDelay } from '../turnSnapshot.ts'

export class GameEvent {
  type: GameEventType
  response: AbstractResponse | null

  constructor(type: GameEventType, response: AbstractResponse | null = null) {
    this.type = type
    this.response = response
  }
}

type GameSocketOptions = {
  onConnected: () => void
  onDisconnected: () => void
  onStatus: (status: string) => void
  onEvent: (event: GameEvent) => void
}

const STALE_SNAPSHOT_EVENT_TYPES_TO_DROP = new Set<GameEventType>([
  EventType.TURN_ADVANCED,
  EventType.DICE_TOBE_ROLLED,
  EventType.HOUSE_TOBE_SETUP,
  EventType.ROAD_TOBE_SETUP,
  EventType.PLAYER_ACTION_STARTED,
  EventType.MONOPOLY_ACTION_STARTED,
  EventType.YEAR_OF_PLENTY_ACTION_STARTED,
  EventType.DROP_CARDS_ACTION_STARTED,
  EventType.KNIGHT_MOVE_ROBBER_ACTION_STARTED,
  EventType.KNIGHT_TAKE_RESOURCE_ACTION_STARTED,
  EventType.GAME_SYNC,
])

const EXPECTED_PUBLIC_EVENT_SEQUENCE_KEY = 'expectedPublicEventSequence'
const PUBLIC_SEQUENCE_GAP_RESYNC_MS = 750

type PendingPublicEvent = {
  event: AbstractResponse
  eventType: GameEventType
}

export class GameSocket {
  private client: Client | null = null
  private latestServerTurnId = 0
  private expectedPublicEventSequence: number | null = null
  private expectedPublicEventSequenceFromStorage = false
  private pendingPublicEvents = new Map<number, PendingPublicEvent>()
  private publicSequenceGapTimer: ReturnType<typeof setTimeout> | null = null
  private readonly endpoint: string

  constructor(endpoint: string = GameConfig.GAME_SOCKET_URL) {
    this.endpoint = endpoint
  }

  connect(options: GameSocketOptions) {
    const client = new Client({
      webSocketFactory: () => new SockJS(this.endpoint),
      reconnectDelay: 5000,
      onConnect: () => {
        options.onConnected()
        options.onStatus('Connected')

        const onMessage = (message: IMessage, enforcePublicSequence = false) => {
          console.log('Received message from server:', message.body)
          const event: AbstractResponse = JSON.parse(message.body)
          const eventType = event.type as GameEventType

          if (eventType === EventType.GAME_SYNC) {
            const syncSequence = Number(event.publicEventSequence ?? 0)
            if (Number.isFinite(syncSequence) && syncSequence >= 0) {
              this.rememberSyncPublicEventSequence(syncSequence)
            }
          }

          if (enforcePublicSequence) {
            this.handlePublicEvent(event, eventType, options)
            return
          }

          this.processEvent(event, eventType, options)
        }

        client.subscribe(GameConfig.GAME_TOPIC_URL, (message: IMessage) => {
          onMessage(message, true)
        })

        client.subscribe(GameConfig.GAME_USER_QUEUE_URL, (message: IMessage) => {
          onMessage(message)
        })

        client.subscribe(GameConfig.EVENT_TOPIC_URL, (message: IMessage) => {
          onMessage(message, true)
        })

        const playerId: string = localStorage.getItem('playerId') ?? ''
        if (playerId) {
          client.subscribe(`/topic/player/${playerId}${GameConfig.PLAYER_SYNC_TOPIC_SUFFIX}`, (message: IMessage) => {
            onMessage(message)
          })
        }

        client.publish({ destination: GameConfig.GAME_READY, body: JSON.stringify(new GameReadyRequest(playerId)) })
        if (playerId) {
          client.publish({ destination: GameConfig.GAME_SYNC, body: JSON.stringify(new GameReadyRequest(playerId)) })
        }
      },
      onDisconnect: () => {
        options.onDisconnected()
        options.onStatus('Disconnected')
      },
      onStompError: () => {
        options.onStatus('Server reported a STOMP error')
      },
      onWebSocketError: () => {
        options.onStatus('WebSocket connection failed')
      },
    })

    this.client = client
    client.activate()
  }

  disconnect() {
    this.client?.deactivate()
    this.client = null
    this.clearPublicSequenceGapTimer()
  }

  private handlePublicEvent(event: AbstractResponse, eventType: GameEventType, options: GameSocketOptions) {
    const sequence = this.readPublicEventSequence(event)
    if (sequence == null) {
      this.processEvent(event, eventType, options)
      return
    }

    this.initializeExpectedPublicEventSequence(sequence)
    if (this.expectedPublicEventSequence == null) {
      this.processEvent(event, eventType, options)
      return
    }

    if (sequence < this.expectedPublicEventSequence) {
      return
    }

    this.pendingPublicEvents.set(sequence, { event, eventType })
    this.drainPendingPublicEvents(options)

    if (this.pendingPublicEvents.size > 0) {
      this.schedulePublicSequenceGapResync()
    }
  }

  private processEvent(event: AbstractResponse, eventType: GameEventType, options: GameSocketOptions) {
    const incomingTurnId = Number(event.currentTurnId ?? 0)

    if (this.latestServerTurnId > 0 && incomingTurnId > 0 && incomingTurnId < this.latestServerTurnId) {
      return
    }
    this.latestServerTurnId = Math.max(this.latestServerTurnId, incomingTurnId)

    if (reloadOnTurnDelay(event)) {
      return
    }
    if (!applyTurnSnapshot(event) && STALE_SNAPSHOT_EVENT_TYPES_TO_DROP.has(eventType)) {
      return
    }
    options.onEvent({ type: eventType, response: event })
  }

  private readPublicEventSequence(event: AbstractResponse) {
    const sequence = Number(event.publicEventSequence ?? 0)
    if (!Number.isFinite(sequence) || sequence <= 0) {
      return null
    }

    return sequence
  }

  private initializeExpectedPublicEventSequence(sequence: number) {
    if (this.expectedPublicEventSequence == null) {
      const storedSequence = this.readStoredExpectedPublicEventSequence()
      if (storedSequence != null) {
        this.expectedPublicEventSequence = storedSequence
        this.expectedPublicEventSequenceFromStorage = true
        return
      }

      this.expectedPublicEventSequence = sequence
    }
  }

  private drainPendingPublicEvents(options: GameSocketOptions) {
    while (this.expectedPublicEventSequence != null) {
      const pending = this.pendingPublicEvents.get(this.expectedPublicEventSequence)
      if (pending == null) {
        break
      }

      this.pendingPublicEvents.delete(this.expectedPublicEventSequence)
      this.setExpectedPublicEventSequence(this.expectedPublicEventSequence + 1)
      this.processEvent(pending.event, pending.eventType, options)
    }

    if (this.pendingPublicEvents.size === 0) {
      this.clearPublicSequenceGapTimer()
    }
  }

  private schedulePublicSequenceGapResync() {
    if (this.publicSequenceGapTimer != null) {
      return
    }

    this.publicSequenceGapTimer = setTimeout(() => {
      this.publicSequenceGapTimer = null

      if (this.pendingPublicEvents.size === 0) {
        return
      }

      console.warn('Public event sequence gap; requesting sync', {
        expectedPublicEventSequence: this.expectedPublicEventSequence,
        pendingPublicEventSequences: Array.from(this.pendingPublicEvents.keys()).sort((a, b) => a - b),
      })
      this.pendingPublicEvents.clear()
      this.requestGameSync()
    }, PUBLIC_SEQUENCE_GAP_RESYNC_MS)
  }

  private clearPublicSequenceGapTimer() {
    if (this.publicSequenceGapTimer == null) {
      return
    }

    clearTimeout(this.publicSequenceGapTimer)
    this.publicSequenceGapTimer = null
  }

  private readStoredExpectedPublicEventSequence() {
    const storedValue = Number(localStorage.getItem(EXPECTED_PUBLIC_EVENT_SEQUENCE_KEY) ?? 0)
    return Number.isFinite(storedValue) && storedValue > 0 ? storedValue : null
  }

  private rememberSyncPublicEventSequence(sequence: number) {
    const expectedSequence = sequence + 1
    if (
      sequence === 0 ||
      this.expectedPublicEventSequence == null ||
      this.expectedPublicEventSequenceFromStorage ||
      expectedSequence >= this.expectedPublicEventSequence
    ) {
      this.setExpectedPublicEventSequence(expectedSequence)
      this.dropStalePendingPublicEvents()
      return
    }

    this.dropStalePendingPublicEvents()
  }

  private setExpectedPublicEventSequence(sequence: number) {
    this.expectedPublicEventSequence = sequence
    this.expectedPublicEventSequenceFromStorage = false
    localStorage.setItem(EXPECTED_PUBLIC_EVENT_SEQUENCE_KEY, String(sequence))
  }

  private dropStalePendingPublicEvents() {
    if (this.expectedPublicEventSequence == null) {
      return
    }

    for (const sequence of this.pendingPublicEvents.keys()) {
      if (sequence < this.expectedPublicEventSequence) {
        this.pendingPublicEvents.delete(sequence)
      }
    }

    if (this.pendingPublicEvents.size === 0) {
      this.clearPublicSequenceGapTimer()
    }
  }

  private requestGameSync() {
    const playerId: string = localStorage.getItem('playerId') ?? ''
    if (!playerId || !this.client?.connected) {
      return
    }

    this.client.publish({ destination: GameConfig.GAME_SYNC, body: JSON.stringify(new GameReadyRequest(playerId)) })
  }

  publish(destination: string, body: AbstractRequest) {
    if (this.client?.connected) {
      this.client.publish({ destination, body: JSON.stringify(body) })
      return true
    }
    return false
  }
}
