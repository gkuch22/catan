export class AbstractRequest {
    playerId: string
    turnId: number
    turnPhase: string | null

    constructor(playerId: string='') {
        this.playerId = playerId
        this.turnId = Number(localStorage.getItem('turnId') ?? '-1')
        this.turnPhase = localStorage.getItem('turnPhase')
    }
}
