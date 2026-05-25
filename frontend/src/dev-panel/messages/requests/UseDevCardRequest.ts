import type { TurnPhase,DevCard } from "../../../GeneralTypes.ts"

export class UseDevCardRequest{
    devCard: DevCard 
    playerId: string
    turnId: number
    turnPhase: TurnPhase

    constructor(playerId: string, turnId: number, turnPhase:TurnPhase,devcard:DevCard) {
        this.devCard = devcard
        this.playerId = playerId
        this.turnId = turnId
        this.turnPhase = turnPhase
    }
}