import { AbstractResponse } from "./messages/responses/abstract_response"
import type { GameEvent } from "./socket"

type EventHandler = (event: AbstractResponse) => void
type EventHandlersByType = Partial<Record<string, EventHandler>>

export class EventOrganizer {
    private events: Map<string, EventHandler>

    constructor(events: EventHandlersByType = {}) {
        this.events = new Map()

        Object.entries(events).forEach(([type, handler]) => {
            if (handler) {
                this.events.set(type as string, handler)
            }
        })
    }

    register(type: string, handler: EventHandler) {
        this.events.set(type, handler)
    }

    get(type: string) {
        return this.events.get(type)
    }

    handle(event: GameEvent) {
        const handler = this.events.get(event.type)
        console.log('Handling event of type:', event.type)
        if (!event.response) {
            return
        }
        handler?.(event.response)
    }
}