import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import * as LobbyConfig from './LobbyConfig'
import type { AbstractResponse } from './LobbyMessages/Responses/AbstractResponse'
import type { AbstractRequest } from './LobbyMessages/Requests/AbstractRequest'
import { OpenPageRequest } from './LobbyMessages/Requests/OpenPageRequest'

export const LobbyEventType = {
  PAGE_OPENED: 'PAGE_OPENED',
  JOIN: 'JOIN',
  READY: 'READY',
  LEAVE: 'LEAVE',
  GAME_STARTED: 'GAME_STARTED',
} as const

export type LobbyEventType =
  (typeof LobbyEventType)[keyof typeof LobbyEventType]

export class PlayerLobbyState {
  id: string
  name: string
  ready: boolean

  constructor(id: string, name: string, ready: boolean) {
    this.id = id
    this.name = name
    this.ready = ready
  }
}

export type LobbyEvent = {
  type: LobbyEventType
  response: AbstractResponse
}

type LobbySocketOptions = {
  onConnected: () => void
  onDisconnected: () => void
  onStatus: (status: string) => void
  onEvent: (event: LobbyEvent) => void
}


export class LobbySocket{
  private client: Client | null = null
  private readonly endpoint: string

  constructor(endpoint: string = LobbyConfig.LOBBY_SOCKET_URL) {
    this.endpoint = endpoint
  }

  connect(options: LobbySocketOptions) {
    const client = new Client({
      webSocketFactory: () => new SockJS(this.endpoint),
      reconnectDelay: 5000,
      onConnect: () => {
        options.onConnected()
        options.onStatus('Connected')

        const onMessage = (message: IMessage) => {
          try {
            console.log('Received message from server:', message.body)
            const event: AbstractResponse = JSON.parse(message.body)
            options.onEvent({ type: event.type as LobbyEventType, response: event })
          } catch {
            options.onStatus('Received invalid message from server')
          }
        }

        client.subscribe(LobbyConfig.LOBBY_TOPIC_URL, (message: IMessage) => {
          onMessage(message)
        })

        client.subscribe(LobbyConfig.LOBBY_USER_QUEUE_URL, (message: IMessage) => {
          onMessage(message)
        })

        const playerId: string = localStorage.getItem('playerId') ?? '';
        // send page open event to get current lobby state
        client.publish({ destination: LobbyConfig.LOBBY_OPENED_URL, body: JSON.stringify(new OpenPageRequest(playerId)) })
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
