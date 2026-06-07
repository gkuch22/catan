import type { TurnPhase } from '../requests/TurnPhase'
import type { EventType } from './EventType'

export abstract class AbstractResponse {
    status!: string
    type!: EventType
    currentPlayerId!: string
    currentTurnId!: number
    turnPhase!: TurnPhase
    createdAtMs!: number
    publicEventSequence?: number
}
