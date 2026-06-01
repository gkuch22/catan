import { getTurnRequestMetadata } from "../../../turnSnapshot"

export class AbstractRequest {
    playerId: string
    turnId: number
    turnPhase: string | null

    constructor(playerId: string='') {
        const { turnId, turnPhase } = getTurnRequestMetadata()
        this.playerId = playerId
        this.turnId = turnId
        this.turnPhase = turnPhase
    }
}
