import type { TurnPhase } from "../../../GeneralTypes.ts"

export class BuyDevCardRequest{
    playerId: string
    turnId: number
    turnPhase: TurnPhase

    constructor(playerId: string, turnId: number, turnPhase: TurnPhase) {
        this.playerId = playerId
        this.turnId = turnId
        this.turnPhase = turnPhase
    }
}
