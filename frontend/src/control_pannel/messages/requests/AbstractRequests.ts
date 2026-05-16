import type { TurnPhase } from "./TurnPhase"

export class AbstractRequest {
    playerId: string
    turnId: number
    turnPhase: TurnPhase

    constructor(playerId: string, turnId: number, turnPhase:TurnPhase) {
        this.playerId = playerId
        this.turnId = turnId
        this.turnPhase = turnPhase
    }
}