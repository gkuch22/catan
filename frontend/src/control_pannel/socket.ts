import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import * as GameConfig from './GameConfig.ts'
import { AbstractResponse } from './messages/responses/abstract_response.ts'
import { AbstractRequest } from '../lobby/LobbyMessages/Requests/AbstractRequest.ts'
import { GameReadyRequest } from './messages/requests/GameReadyRequest.ts'
import type { EventType } from './messages/responses/EventType.ts'
import { applyTurnSnapshot, reloadOnTurnDelay } from '../turnSnapshot.ts'

export class GameEvent {
  type: EventType
  response: AbstractResponse | null

  constructor(type: EventType, response: AbstractResponse | null = null) {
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

export class GameSocket {
  private client: Client | null = null
  private latestServerTurnId = 0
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

        const onMessage = (message: IMessage) => {
          console.log('Received message from server:', message.body)
          const event: AbstractResponse = JSON.parse(message.body)
          const incomingTurnId = Number(event.currentTurnId ?? 0)

          if (this.latestServerTurnId > 0 && incomingTurnId > 0 && incomingTurnId < this.latestServerTurnId) {
            return
          }
          this.latestServerTurnId = Math.max(this.latestServerTurnId, incomingTurnId)
          // TODO: same check for version

          if (reloadOnTurnDelay(event)) {
            return
          }
          applyTurnSnapshot(event)
          options.onEvent({ type: event.type as EventType, response: event })
        }

        client.subscribe(GameConfig.GAME_TOPIC_URL, (message: IMessage) => {
          onMessage(message)
        })

        client.subscribe(GameConfig.GAME_USER_QUEUE_URL, (message: IMessage) => {
          onMessage(message)
        })

        client.subscribe(GameConfig.EVENT_TOPIC_URL, (message: IMessage) => {
          onMessage(message)
        })

        const playerId: string = localStorage.getItem('playerId') ?? ''

        client.publish({ destination: GameConfig.GAME_READY, body: JSON.stringify(new GameReadyRequest(playerId)) })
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

  publish(destination: string, body: AbstractRequest) {
    if (this.client?.connected) {
      this.client.publish({ destination, body: JSON.stringify(body) })
      return true
    }
    return false
  }
}
