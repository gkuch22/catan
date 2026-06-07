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

export class GameSocket {
  private client: Client | null = null
  private latestServerTurnId = 0
  private expectedPublicEventSequence: number | null = null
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

          if (enforcePublicSequence && !this.acceptPublicEventSequence(event)) {
            return
          }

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
  }

  private acceptPublicEventSequence(event: AbstractResponse) {
    const sequence = Number(event.publicEventSequence ?? 0)
    if (!Number.isFinite(sequence) || sequence <= 0) {
      return true
    }

    if (this.expectedPublicEventSequence == null) {
      this.setExpectedPublicEventSequence(sequence + 1)
      return true
    }

    if (sequence === this.expectedPublicEventSequence) {
      this.setExpectedPublicEventSequence(this.expectedPublicEventSequence + 1)
      return true
    }

    if (sequence < this.expectedPublicEventSequence) {
      return false
    }

    console.warn('Public event sequence gap; reloading page to resync', {
      expectedPublicEventSequence: this.expectedPublicEventSequence,
      receivedPublicEventSequence: sequence,
      eventType: event.type,
      currentTurnId: event.currentTurnId,
      turnPhase: event.turnPhase,
    })
    window.location.reload()
    return false
  }

  private readStoredExpectedPublicEventSequence() {
    const storedValue = Number(localStorage.getItem(EXPECTED_PUBLIC_EVENT_SEQUENCE_KEY) ?? 0)
    return Number.isFinite(storedValue) && storedValue > 0 ? storedValue : null
  }

  private rememberSyncPublicEventSequence(sequence: number) {
    const expectedSequence = sequence + 1
    if (sequence === 0) {
      this.setExpectedPublicEventSequence(expectedSequence)
      return
    }

    const storedExpectedSequence = this.readStoredExpectedPublicEventSequence()
    if (storedExpectedSequence == null || expectedSequence >= storedExpectedSequence) {
      this.setExpectedPublicEventSequence(expectedSequence)
      return
    }

    this.expectedPublicEventSequence = storedExpectedSequence
  }

  private setExpectedPublicEventSequence(sequence: number) {
    this.expectedPublicEventSequence = sequence
    localStorage.setItem(EXPECTED_PUBLIC_EVENT_SEQUENCE_KEY, String(sequence))
  }

  publish(destination: string, body: AbstractRequest) {
    if (this.client?.connected) {
      this.client.publish({ destination, body: JSON.stringify(body) })
      return true
    }
    return false
  }
}
