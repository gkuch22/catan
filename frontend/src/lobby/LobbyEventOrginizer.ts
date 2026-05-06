import type { AbstractResponse } from './LobbyMessages/Responses/AbstractResponse'
import type { LobbyEvent, LobbyEventType } from './LobbySocket'

type LobbyEventHandler = (event: AbstractResponse) => void
type LobbyEventHandlersByType = Partial<Record<LobbyEventType, LobbyEventHandler>>

export class EventOrganizer {
    private events: Map<LobbyEventType, LobbyEventHandler>

    constructor(events: LobbyEventHandlersByType = {}) {
        this.events = new Map()

        Object.entries(events).forEach(([type, handler]) => {
            if (handler) {
                this.events.set(type as LobbyEventType, handler)
            }
        })
    }

    register(type: LobbyEventType, handler: LobbyEventHandler) {
        this.events.set(type, handler)
    }

    get(type: LobbyEventType) {
        return this.events.get(type)
    }

    handle(event: LobbyEvent) {
        const handler = this.events.get(event.type)
        handler?.(event.response)
    }
}