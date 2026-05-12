export class AbstractRequest {
    playerId: string
    turnId: number

    constructor(playerId: string, turnId: number) {
        this.playerId = playerId
        this.turnId = turnId
    }
}